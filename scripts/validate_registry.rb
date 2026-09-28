#!/usr/bin/env ruby
require "yaml"
require "json"
require "set"

root=File.expand_path("..",__dir__)
load_yaml=->(p){YAML.load_file(File.join(root,p),aliases:true)}
repositories=(load_yaml.call("registry/repositories.yaml")["repositories"]||[])
products_document=load_yaml.call("registry/products.yaml")
abort "registry/products.yaml schemaVersion must be 1" unless products_document["schemaVersion"]==1
products_raw=(products_document["products"]||{})
products=products_raw.is_a?(Hash) ? products_raw.map{|id,v| v.merge("id"=>id)} : products_raw
integrations_document=load_yaml.call("registry/integrations.yaml")
abort "registry/integrations.yaml schemaVersion must be a positive integer" unless integrations_document["schemaVersion"].is_a?(Integer) && integrations_document["schemaVersion"]>0
integrations=(integrations_document["integrations"]||[])
contracts_document=load_yaml.call("registry/contracts.yaml")
abort "registry/contracts.yaml schemaVersion must be 1" unless contracts_document["schemaVersion"]==1
contracts=(contracts_document["contracts"]||[])

repo_ids=repositories.map{|r|r["id"].to_s}.to_set
repo_names=repositories.map{|r|r["github"].to_s}.reject(&:empty?).to_set
repo_references=repo_ids | repo_names
product_ids=products.map{|p|p["id"].to_s}.to_set
abort "duplicate repository ids" unless repo_ids.size==repositories.size
abort "duplicate product ids" unless product_ids.size==products.size
integration_ids=integrations.map{|i|i["id"].to_s}
abort "integration id cannot be empty" if integration_ids.any?(&:empty?)
abort "duplicate integration ids" unless integration_ids.uniq.size==integration_ids.size
contract_ids=contracts.map{|contract|contract["id"].to_s}
abort "contract id cannot be empty" if contract_ids.any?(&:empty?)
abort "duplicate contract ids" unless contract_ids.uniq.size==contract_ids.size

repositories.each do |r|
  id=r["id"].to_s
  github=r["github"].to_s
  branch=r["branch"].to_s
  abort "repository #{id} missing github" if github.empty?
  abort "repository #{id} has invalid github path" unless github.match?(/\A[A-Za-z0-9_.-]+\/[A-Za-z0-9_.-]+\z/)
  abort "repository #{id} missing branch" if branch.empty?
  abort "repository #{id} has invalid branch" unless branch.match?(/\A[A-Za-z0-9._\/-]+\z/)
  validation_branch=r["validationBranch"].to_s
  abort "repository #{id} has invalid validationBranch" unless validation_branch.empty? || validation_branch.match?(/\A[A-Za-z0-9._\/-]+\z/)
end

products.each do |p|
  id=p["id"].to_s
  abort "product id cannot be empty" if id.empty?
  abort "product #{id} missing name" if p["name"].to_s.strip.empty?
  abort "product #{id} has invalid status" unless %w[active planned beta deprecated].include?(p["status"].to_s)
  repository=p["repository"].to_s
  next if p["status"]=="planned" && repository.empty?
  abort "product #{id} missing repository" if repository.empty?
  abort "product #{id} references unknown repository #{repository}" unless repo_references.include?(repository)
  path=p["path"].to_s
  next if path.empty?
  abort "product #{id} has unsafe path #{path}" if path.start_with?("/") || path.split("/").include?("..")
  full_path=File.join(root,path)
  abort "product #{id} path does not exist: #{path}" unless File.directory?(full_path)
  abort "product #{id} missing README: #{path}/README.md" unless File.file?(File.join(full_path,"README.md"))
end

# The JSON catalog is consumed by tooling; keep it aligned with the YAML source
# of truth so the ecosystem does not silently expose conflicting product lists.
json_catalog=JSON.parse(File.read(File.join(root,"registry/products.json")))
abort "registry/products.json schemaVersion must be 1" unless json_catalog["schemaVersion"]==1
json_products=json_catalog.fetch("products")
abort "registry/products.json products must be an array" unless json_products.is_a?(Array)
json_ids=json_products.map{|p|p.fetch("id").to_s}
abort "duplicate product ids in registry/products.json" unless json_ids.uniq.size==json_ids.size
abort "registry/products.json and registry/products.yaml product IDs differ" unless json_ids.to_set==product_ids
yaml_by_id=products.to_h{|p|[p["id"].to_s,p]}
json_products.each do |p|
  id=p.fetch("id").to_s
  yaml_product=yaml_by_id.fetch(id)
  %w[repository status path].each do |key|
    left=p[key].to_s
    right=yaml_product[key].to_s
    abort "product #{id} has mismatched #{key} between JSON and YAML" unless left==right
  end
  path=p["path"].to_s
  next if path.empty?
  abort "product #{id} has unsafe JSON path #{path}" if path.start_with?("/") || path.split("/").include?("..")
  full_path=File.join(root,path)
  abort "product #{id} JSON path does not exist: #{path}" unless File.directory?(full_path)
  abort "product #{id} JSON path missing README: #{path}/README.md" unless File.file?(File.join(full_path,"README.md"))
end

integrations.each do |i|
  id=i["id"].to_s
  abort "integration id cannot be empty" if id.empty?
  contract=i["contract"].to_s
  abort "integration #{id} references unknown contract #{contract}" unless contract.empty? || contract_ids.include?(contract)

  # Governance-only capabilities may be owned by the control plane without
  # declaring producer/consumer endpoints. Validate the owner explicitly.
  if i.key?("owner")
    owner=i["owner"].to_s
    abort "integration #{id} missing owner" if owner.empty?
    abort "integration #{id}: unknown owner #{owner}" unless repo_ids.include?(owner) || product_ids.include?(owner)
    next
  end

  %w[producer consumer].each do |k|
    values=i[k].is_a?(Array) ? i[k] : [i[k]]
    values=values.map(&:to_s).reject(&:empty?)
    abort "integration #{id} missing #{k}" if values.empty?
    values.each do |v|
      # Explicit shared/external endpoints are valid integration boundaries.
      next if %w[external all ecosystem n8n].include?(v)
      abort "integration #{id}: unknown #{k} #{v}" unless repo_ids.include?(v) || product_ids.include?(v)
    end
  end
end

puts({repositories:repositories.size,products:products.size,integrations:integrations.size,status:"ok"}.to_json)

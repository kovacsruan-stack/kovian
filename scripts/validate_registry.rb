#!/usr/bin/env ruby
require "yaml"
require "json"
require "set"

root=File.expand_path("..",__dir__)
load_yaml=->(p){YAML.load_file(File.join(root,p),aliases:true)}
repositories=(load_yaml.call("registry/repositories.yaml")["repositories"]||[])
products_raw=(load_yaml.call("registry/products.yaml")["products"]||{})
products=products_raw.is_a?(Hash) ? products_raw.map{|id,v| v.merge("id"=>id)} : products_raw
integrations=(load_yaml.call("registry/integrations.yaml")["integrations"]||[])

# Keep the human-readable YAML registry and machine-readable JSON catalog aligned.
products_json=JSON.parse(File.read(File.join(root,"registry/products.json")))
json_products=products_json.fetch("products")
yaml_by_id=products.to_h{|p|[p["id"],p]}
json_by_id=json_products.to_h{|p|[p["id"],p]}
abort "duplicate product ids in JSON catalog" unless json_by_id.size==json_products.size
abort "product registry IDs differ between YAML and JSON" unless yaml_by_id.keys.to_set==json_by_id.keys.to_set
yaml_by_id.each do |id,p|
  json=json_by_id.fetch(id)
  %w[name repository].each do |field|
    next if p[field].to_s==json[field].to_s
    abort "product #{id}: #{field} differs between YAML and JSON"
  end
end
abort "expected control-plane entry kovian" unless yaml_by_id.key?("kovian")
portfolio_ids=yaml_by_id.keys-["kovian"]
abort "expected exactly 16 product experiences, found #{portfolio_ids.size}" unless portfolio_ids.size==16
abort "products catalog schemaVersion must be 1" unless products_json["schemaVersion"]==1

repo_ids=repositories.map{|r|r["id"]}.to_set
product_ids=products.map{|p|p["id"]}.to_set
abort "duplicate repository ids" unless repo_ids.size==repositories.size
abort "duplicate product ids" unless product_ids.size==products.size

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
  repository=p["repository"].to_s
  next if p["status"]=="planned" && repository.empty?
  abort "product #{id} missing repository" if repository.empty?
  next if p["status"]=="planned" && !repo_ids.include?(repository)
  abort "product #{id} references unknown repository #{repository}" unless repo_ids.include?(repository)
end

integrations.each do |i|
  id=i["id"].to_s
  %w[producer consumer].each do |k|
    values=i[k].is_a?(Array) ? i[k] : [i[k]]
    values=values.map(&:to_s).reject(&:empty?)
    abort "integration #{id} missing #{k}" if values.empty?
    values.each do |v|
      next if v=="external"
      abort "integration #{id}: unknown #{k} #{v}" unless repo_ids.include?(v) || product_ids.include?(v)
    end
  end
end

puts({repositories:repositories.size,products:products.size,integrations:integrations.size,status:"ok"}.to_json)
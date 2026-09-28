<sub>#!/usr/bin/env ruby
require "yaml"
require "json"
require "set"

root=File.expand_path("..",__dir__)
load_yaml=->(p){YAML.load_file(File.join(root,p),aliases:true)}
repositories=(load_yaml.call("registry/repositories.yaml")["repositories"]||[])
products_raw=(load_yaml.call("registry/products.yaml")["products"]||{})
products=products_raw.is_a?(Hash) ? products_raw.map{|id,v| v.merge("id"=>id)} : products_raw
integrations=(load_yaml.call("registry/integrations.yaml")["integrations"]||[])
json_products=JSON.parse(File.read(File.join(root,"registry/products.json")))["products"] || []
json_ids=json_products.map{|p|p["id"]}.to_set
yaml_ids=products.map{|p|p["id"]}.to_set
abort "JSON/YAML product registry mismatch" unless json_ids==yaml_ids
abort "expected 16 products plus control plane" unless (product_ids-["kovian"]).size==16 && product_ids.include?("kovian")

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
</sub>
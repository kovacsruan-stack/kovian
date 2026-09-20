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

repo_ids=repositories.map{|r|r["id"]}.to_set
product_ids=products.map{|p|p["id"]}.to_set
abort "duplicate repository ids" unless repo_ids.size==repositories.size
abort "duplicate product ids" unless product_ids.size==products.size
repositories.each do |r|
  abort "repository #{r["id"]} missing github" if r["github"].to_s.empty?
  abort "repository #{r["id"]} missing branch" if r["branch"].to_s.empty?
end
products.each do |p|
  abort "product #{p["id"]} missing repository" if p["repository"].to_s.empty?
end
integrations.each do |i|
  %w[producer consumer].each do |k|
    v=i[k].to_s
    abort "integration #{i["id"]} missing #{k}" if v.empty?
    next if v=="external"
    abort "integration #{i["id"]}: unknown #{k} #{v}" unless repo_ids.include?(v) || product_ids.include?(v)
  end
end
puts({repositories:repositories.size,products:products.size,integrations:integrations.size,status:"ok"}.to_json)

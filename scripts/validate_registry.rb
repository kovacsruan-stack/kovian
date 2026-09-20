#!/usr/bin/env ruby
require "yaml"
require "json"
require "set"
root=File.expand_path("..",__dir__)
load_yaml=->(p){YAML.load_file(File.join(root,p),aliases:true)}
repos=load_yaml.call("registry/repositories.yaml")["repositories"]||[]
products=load_yaml.call("registry/products.yaml")["products"]||[]
integrations=load_yaml.call("registry/integrations.yaml")["integrations"]||[]
repo_ids=repos.map{|r|r["id"]}.to_set
product_ids=products.map{|p|p["id"]}.to_set
abort "duplicate repository ids" unless repo_ids.size==repos.size
abort "duplicate product ids" unless product_ids.size==products.size
repos.each{|r| abort "repository #{r["id"]} missing full_name" if r["full_name"].to_s.empty?}
integrations.each do |i|
 %w[source target].each{|k| v=i[k]; abort "integration #{i["id"]} missing #{k}" if v.to_s.empty?; abort "integration #{i["id"]}: unknown #{k} #{v}" unless repo_ids.include?(v)||product_ids.include?(v)}
end
puts({repositories:repos.size,products:products.size,integrations:integrations.size,status:"ok"}.to_json)

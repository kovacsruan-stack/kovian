#!/usr/bin/env ruby
# frozen_string_literal: true
require "yaml"

ROOT = File.expand_path("..", __dir__)
registry = YAML.load_file(File.join(ROOT, "registry", "repositories.yaml"), aliases: true)
integrations = YAML.load_file(File.join(ROOT, "registry", "integrations.yaml"), aliases: true)
contracts = YAML.load_file(File.join(ROOT, "registry", "contracts.yaml"), aliases: true)
failures = []
%w[factory identity analytics operations release constitution security ai-governance feature-flags billing chaos intelligence agents knowledge research evaluation simulation proactive computer-use digital-twin self-improvement voice mobile forecasting skills research simulation computer-use agents knowledge].each do |name|
  path = File.join(ROOT, "registry", "#{name}.yaml")
  failures << "missing platform registry: #{name}" unless File.file?(path)
end
repos = registry.fetch("repositories", [])
ids = repos.map { |r| r.fetch("id") }
%w[kovian kovi-ai kovian-fitness kovian-finance].each do |id|
  failures << "missing repository: #{id}" unless ids.include?(id)
end

constitution = YAML.load_file(File.join(ROOT, "registry", "constitution.yaml"), aliases: true)
failures << "constitution missing immutable governance baseline" unless constitution["status"] == "immutable-governance-baseline"
contracts_by_id = contracts.fetch("contracts", []).to_h { |c| [c.fetch("id"), c] }
integrations.fetch("integrations", []).each do |integration|
  contract = contracts_by_id[integration.fetch("contract")]
  failures << "integration #{integration.fetch("id")} references missing contract" unless contract
end

required = {
  "kovi-fitness" => { "access" => "governed", "trust" => "signed-hmac", "mutation_boundary" => "fitness-owned" },
  "kovi-finance" => { "access" => "read-only", "trust" => "governed-tool", "mutation_boundary" => "finance-owned" }
}
integrations_by_id = integrations.fetch("integrations", []).to_h { |i| [i.fetch("id"), i] }
required.each do |id, expected|
  item = integrations_by_id[id]
  failures << "missing integration: #{id}" unless item
  next unless item
  expected.each { |key, value| failures << "#{id}: expected #{key}=#{value}" unless item[key] == value }
end

if failures.any?
  warn failures.map { |f| "RELEASE CHECK FAILED: #{f}" }
  exit 1
end

puts "Release readiness registry checks passed."

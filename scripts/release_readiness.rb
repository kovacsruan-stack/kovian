#!/usr/bin/env ruby
# frozen_string_literal: true
require "yaml"

ROOT = File.expand_path("..", __dir__)
registry = YAML.load_file(File.join(ROOT, "registry", "repositories.yaml"), aliases: true)
integrations = YAML.load_file(File.join(ROOT, "registry", "integrations.yaml"), aliases: true)
contracts = YAML.load_file(File.join(ROOT, "registry", "contracts.yaml"), aliases: true)
failures = []

required_registries = %w[factory identity analytics operations release constitution security ai-governance feature-flags billing chaos intelligence agents knowledge research evaluation simulation proactive computer-use digital-twin self-improvement voice mobile forecasting skills]
required_registries.each do |name|
  path = File.join(ROOT, "registry", "#{name}.yaml")
  failures << "missing platform registry: #{name}" unless File.file?(path)
end

failures << "repositories registry schemaVersion must be 1" unless registry["schemaVersion"] == 1
repos = registry.fetch("repositories", [])
ids = repos.map { |r| r.fetch("id") }
failures << "duplicate repository ids" unless ids.uniq.length == ids.length
repos.each do |repo|
  id = repo.fetch("id")
  github = repo["github"]
  failures << "repository #{id}: missing github repository" unless github.is_a?(String) && github.match?(/\A[^\/\s]+\/[^\/\s]+\z/)
  failures << "repository #{id}: missing branch" unless repo["branch"].is_a?(String) && !repo["branch"].strip.empty?
end
%w[kovian kovi-ai kovian-fitness kovian-finance].each do |id|
  failures << "missing repository: #{id}" unless ids.include?(id)
end

constitution = YAML.load_file(File.join(ROOT, "registry", "constitution.yaml"), aliases: true)
failures << "constitution missing immutable governance baseline" unless constitution["status"] == "immutable-governance-baseline"

capability_file = YAML.load_file(File.join(ROOT, "registry", "capabilities.yaml"), aliases: true)
capabilities = capability_file.fetch("capabilities", {})
failures << "capability registry is empty" if capabilities.empty?

contract_list = contracts.fetch("contracts", [])
contract_ids = contract_list.map { |c| c.fetch("id") }
failures << "duplicate contract ids" unless contract_ids.uniq.length == contract_ids.length
contracts_by_id = contract_list.to_h { |c| [c.fetch("id"), c] }

integration_list = integrations.fetch("integrations", [])
integration_ids = integration_list.map { |i| i.fetch("id") }
failures << "duplicate integration ids" unless integration_ids.uniq.length == integration_ids.length
integration_list.each do |integration|
  contract = contracts_by_id[integration.fetch("contract")]
  failures << "integration #{integration.fetch("id")} references missing contract" unless contract
end

required = {
  "kovi-fitness" => { "access" => "governed", "trust" => "signed-hmac", "mutation_boundary" => "fitness-owned" },
  "kovi-finance" => { "access" => "read-only", "trust" => "governed-tool", "mutation_boundary" => "finance-owned" }
}
integrations_by_id = integration_list.to_h { |i| [i.fetch("id"), i] }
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

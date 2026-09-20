#!/usr/bin/env ruby
# frozen_string_literal: true
require "yaml"

ROOT = File.expand_path("..", __dir__)
registry = YAML.load_file(File.join(ROOT, "registry", "repositories.yaml"), aliases: true)
integrations = YAML.load_file(File.join(ROOT, "registry", "integrations.yaml"), aliases: true)
contracts = YAML.load_file(File.join(ROOT, "registry", "contracts.yaml"), aliases: true)

failures = []
repos = registry.fetch("repositories", [])
ids = repos.map { |r| r.fetch("id") }
%w[kovian kovi-ai kovian-fitness kovian-finance].each do |id|
  failures << "missing repository: #{id}" unless ids.include?(id)
end

contracts_by_id = contracts.fetch("contracts", []).to_h { |c| [c.fetch("id"), c] }
integrations.fetch("integrations", []).each do |integration|
  contract = contracts_by_id[integration.fetch("contract")]
  failures << "integration #{integration.fetch("id")} references missing contract" unless contract
end

required = {
  "kovi-fitness" => %w[signed-hmac governed],
  "kovi-finance" => %w[read-only finance-owned]
}
integrations_by_id = integrations.fetch("integrations", []).to_h { |i| [i.fetch("id"), i] }
required.each do |id, expected|
  item = integrations_by_id[id]
  failures << "missing integration: #{id}" unless item
  next unless item
  failures << "#{id}: unexpected access" unless expected.include?(item["access"])
  failures << "#{id}: unexpected mutation boundary" if item["mutation_boundary"] && !expected.include?(item["mutation_boundary"])
end

if failures.any?
  warn failures.map { |f| "RELEASE CHECK FAILED: #{f}" }
  exit 1
end

puts "Release readiness registry checks passed."

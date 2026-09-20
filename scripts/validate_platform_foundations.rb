#!/usr/bin/env ruby
# frozen_string_literal: true
require "yaml"

ROOT = File.expand_path("..", __dir__)
files = {
  "factory" => ["registry/factory.yaml", "factory"],
  "identity" => ["registry/identity.yaml", "identity"],
  "analytics" => ["registry/analytics.yaml", "analytics"],
  "operations" => ["registry/operations.yaml", "operations"]
}

failures = []
loaded = {}

files.each do |name, (relative, root_key)|
  path = File.join(ROOT, relative)
  begin
    data = YAML.load_file(path, aliases: false)
    failures << "#{name}: schemaVersion must be 1" unless data["schemaVersion"] == 1
    failures << "#{name}: missing #{root_key}" unless data.key?(root_key)
    loaded[name] = data[root_key] || {}
  rescue StandardError => e
    failures << "#{name}: invalid YAML (#{e.class})"
  end
end

factory = loaded["factory"]
templates = factory.fetch("templates", [])
components = factory.fetch("components", [])
template_ids = templates.map { |t| t["id"] }
component_ids = components.map { |c| c["id"] }
failures << "factory: duplicate template ids" if template_ids.uniq.length != template_ids.length
failures << "factory: duplicate component ids" if component_ids.uniq.length != component_ids.length
templates.each do |template|
  template.fetch("components", []).each do |component|
    failures << "factory: template #{template["id"]} references unknown component #{component}" unless component_ids.include?(component)
  end
end

identity = loaded["identity"]
required_identity = %w[subject_id tenant_id status created_at]
failures << "identity: canonical subject is missing" unless identity["canonical_subject"] == "kovian.subject.v1"
failures << "identity: account fields incomplete" unless required_identity.all? { |field| identity.dig("account", "required_fields")&.include?(field) }

analytics = loaded["analytics"]
failures << "analytics: event schema is missing" unless analytics["event_schema"] == "kovian.event.v1"
analytics.fetch("cross_domain", []).each do |item|
  failures << "analytics: cross-domain #{item["id"]} has fewer than two sources" if item.fetch("sources", []).length < 2
end

operations = loaded["operations"]
rto = operations.dig("disaster_recovery", "rto_minutes")
rpo = operations.dig("disaster_recovery", "rpo_minutes")
failures << "operations: RTO/RPO must be positive" unless rto.is_a?(Integer) && rto > 0 && rpo.is_a?(Integer) && rpo > 0

if failures.any?
  warn failures.map { |failure| "FOUNDATION CHECK FAILED: #{failure}" }
  exit 1
end

puts "KOVIAN platform foundation checks passed."

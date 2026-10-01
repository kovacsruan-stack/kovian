#!/usr/bin/env ruby
# frozen_string_literal: true
require "yaml"
require "json"

ROOT = File.expand_path("..", __dir__)
factory = YAML.load_file(File.join(ROOT, "registry", "factory.yaml"), aliases: false).fetch("factory")
templates = factory.fetch("templates").to_h { |item| [item.fetch("id"), item] }
components = factory.fetch("components").to_h { |item| [item.fetch("id"), item] }

template_id = ARGV.fetch(0) { abort "template id is required" }
template = templates[template_id] || abort("unknown template: #{template_id}")
abort("template is not active") unless template["status"] == "active"
abort("invalid template version") unless template["version"].match?(/\A\d+\.\d+\.\d+\z/)

resolved = template.fetch("components").map do |component_id|
  component = components[component_id] || abort("unknown component: #{component_id}")
  abort("component is not active: #{component_id}") unless component["status"] == "active"
  abort("invalid component version: #{component_id}") unless component["version"].match?(/\A\d+\.\d+\.\d+\z/)
  { "id" => component_id, "version" => component["version"], "ownership" => component["ownership"] }
end

puts JSON.pretty_generate(
  "schemaVersion" => 1,
  "template" => template.slice("id", "version", "domain"),
  "components" => resolved,
  "governance" => {
    "proposalApprovalRequired" => true,
    "contractApprovalRequired" => true,
    "deliveryEvidenceRequired" => %w[build tests security],
    "humanApprovalRequiredForLearningPromotion" => true
  }
)

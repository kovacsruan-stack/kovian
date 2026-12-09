# GitHub Actions workflows

## Português
Workflows de integridade, build/teste da aplicação, validação do control plane/plataforma e secret scanning. Consulte cada YAML para gatilhos e comandos exatos: `ci.yml`, `kovian-apps.yml`, `platform.yml`, `validate.yml`, `secret-scan.yml` e `centralize-kovian-snapshots.yml`. O workflow de centralização requer revisão cuidadosa antes de execução. Workflows de validação não devem fazer deploy automaticamente.

## English
Workflows for integrity, application build/tests, control-plane/platform validation, and secret scanning. Read each YAML for exact triggers and commands: `ci.yml`, `kovian-apps.yml`, `platform.yml`, `validate.yml`, `secret-scan.yml`, and `centralize-kovian-snapshots.yml`. The snapshot-centralization workflow needs careful review before execution. Validation workflows should not deploy automatically.
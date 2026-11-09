# KOVIAN 2.0 — Correção de falha na inicialização do backend Desktop (09/11/2026)

## Sintoma

A interface Tauri abria, mas exibia "Falha na Inicialização Desktop" e informava que o processo Java do backend encerrou inesperadamente.

Log analisado:
`%LOCALAPPDATA%\KOVIAN\logs\kovian-desktop-backend.log`

## Causa raiz confirmada

Spring Boot falhava durante a criação do bean `customerController`:

```
BeanCreationException: Error creating bean with name 'customerController'
Failed to instantiate [com.kovian.api.customer.CustomerController]: No default constructor found
Caused by: java.lang.NoSuchMethodException:
com.kovian.api.customer.CustomerController.<init>()
```

O controller possuía dois construtores públicos e o construtor de produção que recebe `Student360Service` não estava anotado com `@Autowired`. Com mais de um construtor e sem seleção explícita, o Spring tentou encontrar um construtor sem argumentos, inexistente.

## Correção no código

Arquivo:
`apps/api/src/main/java/com/kovian/api/customer/CustomerController.java`

Adicionado `@org.springframework.beans.factory.annotation.Autowired` ao construtor de produção:

```java
@org.springframework.beans.factory.annotation.Autowired
public CustomerController(
    JdbcTemplate jdbc,
    TenantAccessService tenantAccess,
    Student360Service student360Service
) {
    this.jdbc = jdbc;
    this.tenantAccess = tenantAccess;
    this.student360Service = student360Service;
}
```

O construtor de dois parâmetros foi preservado para compatibilidade com testes e instanciações existentes. O Spring passa a usar o bean `Student360Service` gerenciado pelo container.

Foi feita uma varredura dos componentes Spring com múltiplos construtores. Os demais componentes relevantes já tinham construtor selecionado por `@Autowired` ou construtor sem argumentos.

## Validação

1. Maven API: 307 testes, zero falhas, zero erros, quatro skips na execução direta.
2. Build limpo isolado com V42 fora da janela de migração desktop: 349 testes, zero falhas, zero erros, dois skips.
3. Inicialização real do JAR com perfil `desktop` contra PostgreSQL 16 descartável com schema V1–V41: concluída.
4. Endpoint `/actuator/health`: HTTP 200, status `UP`, componentes `db`, `readinessState` e `livenessState` todos UP.
5. Pacote final com V42 incluída: novo smoke test de inicialização com Flyway explicitamente desabilitado, PostgreSQL descartável, health UP.
6. `git diff --check`: aprovado.
7. Nenhuma migração foi aplicada ao PostgreSQL persistente do Studio RK durante esta correção.

## JAR implantado

SHA-256:
`807835F365B67578E53A082E110B19C3C0EE966315E8689FE5551A7BF83E1A2C`

Tamanho: 66.128.678 bytes.

Cópias atualizadas e verificadas:
- `D:\GitHub\kovian\_up_\artifacts\private-install\kovian-api-0.1.0-SNAPSHOT.jar` (caminho prioritário do executável atualmente aberto).
- `D:\GitHub\kovian\artifacts\private-install\kovian-api-0.1.0-SNAPSHOT.jar` (origem dos próximos pacotes).
- `D:\GitHub\kovian\apps\api\target\kovian-api-0.1.0-SNAPSHOT.jar`.

Todas as três cópias possuem o mesmo SHA-256 e incluem a migração V42 como recurso do pacote. O perfil desktop permanece com Flyway desabilitado e a configuração de migração controlada permanece preservada.

## Preservação

Backups dos JARs anteriores:
`D:\GitHub\kovian-preservation\backend-startup-fix-prechange-20261109`

JAR validado e preservado:
`D:\GitHub\kovian-preservation\backend-startup-fix-final-20261109-152234`

JAR intermediário sem V42, usado para validar a janela de migração:
`D:\GitHub\kovian-preservation\backend-startup-fix-20261109-152147`

## Ação necessária para validar no Desktop

Na verificação final, o processo `kovian-desktop.exe` já não estava em execução. O JAR foi substituído nos diretórios que o executável consulta no início do processo.

O botão "Tentar novamente" do `AuthGate` apenas repete a verificação de saúde e a inicialização da sessão; ele não cria um novo processo Java/Rust. O backend é iniciado uma vez no `main()` do Tauri.

Abra novamente o mesmo atalho/executável `D:\GitHub\KOVIAN\kovian-desktop.exe`. O novo processo carregará o JAR corrigido. Se uma janela antiga ainda estiver visível, feche-a completamente antes de reabrir. Não é necessário reinstalar o aplicativo.

## Limitação de versionamento

`CustomerController.java` já continha várias alterações não commitadas antes desta correção. Para não incorporar acidentalmente o conjunto de alterações preexistentes em um commit, a correção permanece no working tree e está coberta pelo backup integral e pelos backups individuais. Este relatório foi criado separadamente para manter a continuidade da investigação.

## Estado final

- Causa identificada: sim.
- Código corrigido: sim.
- Testes e inicialização isolada: aprovados.
- JAR implantado nos três caminhos de build/runtime: sim.
- Banco persistente alterado: não.
- Reabertura do aplicativo pelo usuário: pendente.
- Homologação visual após reabertura: pendente.

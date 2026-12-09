package com.dev.quikkkk.modules.management;

import com.dev.quikkkk.modules.management.entity.ContractTemplate;
import com.dev.quikkkk.modules.management.repository.IContractTemplateRepository;
import com.dev.quikkkk.modules.user.entity.StudentGroup;
import com.dev.quikkkk.modules.user.repository.IStudentGroupRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.seed.default-management-data", havingValue = "true")
public class DefaultManagementDataSeeder implements ApplicationRunner {
    private final IStudentGroupRepository studentGroupRepository;
    private final IContractTemplateRepository contractTemplateRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedGroup("Personal Academia", "Alunos de personal trainer em academia.");
        seedGroup("Funcional Adulto", "Alunos de treinamento funcional adulto.");
        seedGroup("Funcional Kids", "Alunos de treinamento funcional infantil.");
        seedGroup("Online", "Alunos de acompanhamento e consultoria online.");

        String common = """
                CONTRATO DE PRESTAÇÃO DE SERVIÇOS DE TREINAMENTO E ACOMPANHAMENTO

                1. IDENTIFICAÇÃO DAS PARTES
                CONTRATANTE: {{NOME_CLIENTE}}, CPF/documento: {{DOCUMENTO_CLIENTE}}, e-mail: {{EMAIL_CLIENTE}}, telefone: {{TELEFONE_CLIENTE}}.
                CONTRATADA/PROFISSIONAL: {{NOME_PROFISSIONAL}}, CPF/CNPJ: {{DOCUMENTO_PROFISSIONAL}}, e-mail: {{EMAIL_PROFISSIONAL}}, telefone/WhatsApp: {{WHATSAPP_PROFISSIONAL}}, registro profissional: {{REGISTRO_PROFISSIONAL}}.

                2. OBJETO
                O presente instrumento tem por objeto a prestação dos serviços descritos no plano contratado, conforme modalidade, frequência, duração, preço e condições comerciais registrados no sistema Team RK.

                3. PLANO E PAGAMENTO
                Plano: {{PLANO}}. Frequência: {{FREQUENCIA}}. Valor: {{VALOR}}. Início: {{DATA_INICIO}}. A forma de cobrança e vencimento seguem o cadastro da contratação. Alterações de plano dependem de nova contratação ou aditivo registrado no sistema.

                4. AGENDAMENTO, CANCELAMENTO E REPOSIÇÃO
                As sessões devem ser realizadas nos horários disponíveis e reservados. Cancelamentos, faltas, reposições, créditos e lista de espera obedecerão às regras do plano contratado e às configurações vigentes no Team RK. Créditos de reposição não representam desconto automático e possuem validade quando prevista no plano.

                5. RESPONSABILIDADES DO PROFISSIONAL
                O profissional prestará o serviço dentro de sua atuação profissional, organizará o acompanhamento contratado e registrará as informações necessárias à execução do serviço. O serviço não substitui atendimento médico ou outro profissional de saúde quando este for necessário.

                6. RESPONSABILIDADES DO CONTRATANTE
                O contratante declara que fornecerá informações verdadeiras e relevantes para o acompanhamento, comunicará limitações, restrições ou alterações importantes e seguirá as orientações de segurança apresentadas durante o serviço. O contratante deve respeitar horários, regras do estabelecimento e condições do plano.

                7. CONDIÇÕES DE SAÚDE E SEGURANÇA
                O contratante declara ter informado, de forma verdadeira, condições que possam interferir na prática de exercícios. Quando houver indicação, dúvida ou condição que exija avaliação profissional de saúde, o contratante deverá buscar orientação adequada antes ou durante a prática.

                8. PROTEÇÃO DE DADOS
                Os dados pessoais serão tratados para execução do contrato, gestão da relação com o aluno, agenda, pagamentos, comunicação, acompanhamento e cumprimento de obrigações legais, observando a legislação aplicável de proteção de dados. O acesso será limitado conforme as permissões do sistema e a necessidade de execução das atividades.

                9. AUTORIZAÇÃO DE USO DE IMAGEM E VOZ
                A autorização abaixo é opcional e deve ser marcada separadamente pelo contratante:
                [ ] AUTORIZO o uso da minha imagem e/ou voz, captadas durante atividades relacionadas ao serviço, para divulgação institucional e de conteúdo profissional do {{NOME_PROFISSIONAL}}/Team RK, incluindo redes sociais, site, materiais digitais e portfólio, sem finalidade diversa da divulgação profissional.
                [ ] NÃO AUTORIZO o uso da minha imagem e/ou voz para divulgação.
                A autorização, quando concedida, poderá ser revogada para utilizações futuras mediante solicitação, respeitados os usos já realizados de forma legítima e os registros necessários para comprovação da contratação.

                10. PROPRIEDADE INTELECTUAL
                Materiais, métodos, fichas, vídeos, textos, avaliações, conteúdos e demais materiais disponibilizados pelo profissional permanecem protegidos pela legislação aplicável e destinam-se ao uso pessoal do contratante, salvo autorização expressa em contrário.

                11. COMUNICAÇÃO
                O contratante autoriza o envio de comunicações necessárias à execução do contrato, como confirmações, avisos de agenda, pagamentos e alterações do serviço, pelos canais cadastrados. Comunicações promocionais deverão observar as preferências e a legislação aplicável.

                12. VIGÊNCIA E ENCERRAMENTO
                A vigência corresponde ao período do plano contratado. O encerramento, cancelamento ou suspensão seguirá as condições comerciais do plano e as regras aplicáveis, incluindo eventuais valores já vencidos e sessões agendadas.

                13. ACEITE ELETRÔNICO
                As partes reconhecem a validade do aceite eletrônico realizado no Team RK, com registro de data, hora, usuário e versão do documento, para fins de comprovação da manifestação de vontade, sem prejuízo dos requisitos legais aplicáveis.

                14. DISPOSIÇÕES FINAIS
                Este contrato deve ser interpretado em conjunto com o plano contratado e seus registros comerciais. Eventuais condições específicas devem ser registradas no sistema antes do aceite. Se alguma disposição for considerada inválida, as demais permanecerão vigentes na medida permitida pela legislação.

                LOCAL E DATA: {{LOCAL_DATA}}.
                CONTRATANTE: {{NOME_CLIENTE}}
                PROFISSIONAL/CONTRATADA: {{NOME_PROFISSIONAL}}
                """;

        seedContract("Contrato - Personal Academia", common + "\n15. MODALIDADE ESPECÍFICA\nO serviço será realizado presencialmente em academia ou local previamente definido, com acompanhamento conforme a frequência e duração do plano. O acesso ao estabelecimento e eventuais taxas de terceiros são de responsabilidade de quem estiver indicado no plano ou nas condições comerciais.");
        seedContract("Contrato - Funcional Adulto", common + "\n15. MODALIDADE ESPECÍFICA\nO serviço consiste em treinamento funcional para público adulto, individual ou em turma, conforme plano contratado, com organização de sessões, horários e capacidade definidos no sistema.");
        seedContract("Contrato - Funcional Kids", common + "\n15. MODALIDADE ESPECÍFICA\nO serviço é destinado a menor de idade e será contratado e aceito por seu responsável legal. O responsável declara possuir poderes para autorizar a participação do menor e compromete-se a manter os dados de contato e informações relevantes atualizados. A autorização de imagem do menor deve ser tratada de forma específica e expressa pelo responsável, sem presunção pelo simples aceite do contrato.");
        seedContract("Contrato - Online", common + "\n15. MODALIDADE ESPECÍFICA\nO serviço é prestado de forma remota, pelos canais e recursos definidos no plano. O contratante é responsável por possuir ambiente e equipamentos adequados à prática, seguir as orientações de segurança e comunicar qualquer intercorrência ou limitação. A prestação online não implica atendimento presencial salvo contratação específica.");

        log.info("Default management data ensured: {} groups and {} contract templates", studentGroupRepository.count(), contractTemplateRepository.count());
    }

    private void seedGroup(String name, String description) {
        if (studentGroupRepository.existsByNameIgnoreCase(name)) return;
        studentGroupRepository.save(StudentGroup.builder()
                .name(name)
                .description(description)
                .active(true)
                .createdBy("SYSTEM")
                .build());
    }

    private void seedContract(String name, String content) {
        if (contractTemplateRepository.findAllByOrderByNameAsc().stream().anyMatch(template -> template.getName().equalsIgnoreCase(name))) return;
        contractTemplateRepository.save(ContractTemplate.builder()
                .name(name)
                .content(content.trim())
                .version("1.0")
                .active(true)
                .createdBy("SYSTEM")
                .build());
    }
}

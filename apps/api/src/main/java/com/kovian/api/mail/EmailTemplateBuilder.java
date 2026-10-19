package com.kovian.api.mail;

/**
 * Generates responsive HTML and accessible plain-text bodies for KOVIAN
 * transactional communications.
 *
 * Uses neutral, professional Brazilian Portuguese and avoids external CDN
 * dependencies so emails render cleanly across webmail and desktop clients.
 */
public final class EmailTemplateBuilder {

    private EmailTemplateBuilder() {}

    public record EmailContent(String subject, String htmlBody, String textBody) {}

    public static EmailContent buildCustomerActivationEmail(
            String customerName,
            String companyName,
            String activationUrl
    ) {
        String cleanName = sanitize(customerName);
        String cleanCompany = sanitize(companyName);
        String subject = "Ative seu acesso ao Portal do Cliente — " + cleanCompany;

        String text = String.format("""
            Olá, %s!

            Você foi convidado para acessar o Portal do Cliente de %s no KOVIAN.

            Através do portal, você poderá visualizar seus agendamentos, créditos de reposição e faturas com segurança.

            Para criar sua senha e ativar sua conta, acesse o link abaixo:
            %s

            Este convite é individual e intransferível. Caso não reconheça este contato, desconsidere esta mensagem.

            Atenciosamente,
            Equipe %s
            """, cleanName, cleanCompany, activationUrl, cleanCompany);

        String html = wrapHtml(
            "Ativação do Portal do Cliente",
            String.format("""
                <h2 style="color: #1e2232; margin: 0 0 16px; font-size: 20px;">Olá, %s!</h2>
                <p style="color: #475467; font-size: 14px; line-height: 1.6; margin: 0 0 16px;">
                    Você foi convidado para acessar o <strong>Portal do Cliente</strong> de <strong>%s</strong>.
                </p>
                <p style="color: #475467; font-size: 14px; line-height: 1.6; margin: 0 0 24px;">
                    Com sua conta autenticada, você poderá acompanhar seus horários marcados, verificar créditos de reposição e consultar faturas em um ambiente privativo e protegido.
                </p>
                <div style="text-align: center; margin: 30px 0;">
                    <a href="%s" style="background-color: #008F78; color: #ffffff; text-decoration: none; padding: 12px 28px; border-radius: 8px; font-weight: 700; font-size: 14px; display: inline-block;">
                        Ativar Meu Acesso
                    </a>
                </div>
                <p style="color: #98a2b3; font-size: 12px; line-height: 1.5; margin: 24px 0 0; word-break: break-all;">
                    Se o botão acima não funcionar, copie e cole o endereço abaixo no seu navegador:<br>
                    <a href="%s" style="color: #008F78;">%s</a>
                </p>
                """, cleanName, cleanCompany, activationUrl, activationUrl, activationUrl),
            cleanCompany
        );

        return new EmailContent(subject, html, text);
    }

    public static EmailContent buildPasswordResetEmail(
            String customerName,
            String resetUrl
    ) {
        String cleanName = sanitize(customerName);
        String subject = "Redefinição de senha — KOVIAN";

        String text = String.format("""
            Olá, %s!

            Recebemos uma solicitação para redefinir a senha da sua conta KOVIAN.

            Para cadastrar uma nova senha, acesse o link abaixo (válido por 2 horas):
            %s

            Se você não solicitou essa redefinição, nenhuma ação é necessária. Sua senha atual permanece segura.

            Atenciosamente,
            Equipe KOVIAN
            """, cleanName, resetUrl);

        String html = wrapHtml(
            "Redefinição de Senha",
            String.format("""
                <h2 style="color: #1e2232; margin: 0 0 16px; font-size: 20px;">Olá, %s!</h2>
                <p style="color: #475467; font-size: 14px; line-height: 1.6; margin: 0 0 16px;">
                    Recebemos uma solicitação para redefinir a senha de acesso à sua conta.
                </p>
                <p style="color: #475467; font-size: 14px; line-height: 1.6; margin: 0 0 24px;">
                    Clique no botão abaixo para definir uma nova senha. Por segurança, este link expira em 2 horas.
                </p>
                <div style="text-align: center; margin: 30px 0;">
                    <a href="%s" style="background-color: #008F78; color: #ffffff; text-decoration: none; padding: 12px 28px; border-radius: 8px; font-weight: 700; font-size: 14px; display: inline-block;">
                        Redefinir Minha Senha
                    </a>
                </div>
                <p style="color: #98a2b3; font-size: 12px; line-height: 1.5; margin: 24px 0 0; word-break: break-all;">
                    Se você não realizou este pedido, ignore este e-mail. Seus dados continuam protegidos.
                </p>
                """, cleanName, resetUrl),
            "KOVIAN SaaS"
        );

        return new EmailContent(subject, html, text);
    }

    public static EmailContent buildTeamInvitationEmail(
            String inviterName,
            String companyName,
            String role,
            String inviteUrl
    ) {
        String cleanInviter = sanitize(inviterName);
        String cleanCompany = sanitize(companyName);
        String cleanRole = translateRole(role);
        String subject = "Convite de equipe: " + cleanCompany + " no KOVIAN";

        String text = String.format("""
            Olá!

            %s convidou você para fazer parte da equipe de %s no KOVIAN com o papel de %s.

            Para aceitar o convite e acessar o workspace, utilize o link a seguir:
            %s

            Este convite é válido por 7 dias e exige uma conta autenticada.

            Atenciosamente,
            Equipe KOVIAN
            """, cleanInviter, cleanCompany, cleanRole, inviteUrl);

        String html = wrapHtml(
            "Convite para Equipe",
            String.format("""
                <h2 style="color: #1e2232; margin: 0 0 16px; font-size: 20px;">Você foi convidado!</h2>
                <p style="color: #475467; font-size: 14px; line-height: 1.6; margin: 0 0 16px;">
                    <strong>%s</strong> convidou você para integrar a equipe de <strong>%s</strong> no KOVIAN.
                </p>
                <p style="color: #475467; font-size: 14px; line-height: 1.6; margin: 0 0 24px;">
                    Função atribuída: <strong style="color: #008F78;">%s</strong>.
                </p>
                <div style="text-align: center; margin: 30px 0;">
                    <a href="%s" style="background-color: #008F78; color: #ffffff; text-decoration: none; padding: 12px 28px; border-radius: 8px; font-weight: 700; font-size: 14px; display: inline-block;">
                        Aceitar Convite de Equipe
                    </a>
                </div>
                <p style="color: #98a2b3; font-size: 12px; line-height: 1.5; margin: 24px 0 0;">
                    Este convite expira em 7 dias.
                </p>
                """, cleanInviter, cleanCompany, cleanRole, inviteUrl),
            cleanCompany
        );

        return new EmailContent(subject, html, text);
    }

    private static String wrapHtml(String headerTitle, String bodyContent, String footerSender) {
        return String.format("""
            <!DOCTYPE html>
            <html lang="pt-BR">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>%s</title>
            </head>
            <body style="margin: 0; padding: 24px 12px; background-color: #f7f8fb; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif;">
                <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%%" style="max-width: 580px; margin: 0 auto; background-color: #ffffff; border-radius: 12px; border: 1px solid #e8eaf2; overflow: hidden;">
                    <tr>
                        <td style="padding: 24px 32px; background: linear-gradient(135deg, #004C4A 0%%, #008F78 100%%); color: #ffffff;">
                            <strong style="font-size: 18px; letter-spacing: 0.08em;">KOVIAN</strong>
                        </td>
                    </tr>
                    <tr>
                        <td style="padding: 32px;">
                            %s
                        </td>
                    </tr>
                    <tr>
                        <td style="padding: 20px 32px; background-color: #fbfbfd; border-top: 1px solid #f0f1f6; font-size: 11px; color: #98a2b3; text-align: center;">
                            Enviado com segurança por <strong>%s</strong> através da plataforma KOVIAN.<br>
                            Este é um e-mail transacional automatizado.
                        </td>
                    </tr>
                </table>
            </body>
            </html>
            """, headerTitle, bodyContent, footerSender);
    }

    private static String sanitize(String input) {
        if (input == null) return "";
        return input.trim()
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;");
    }

    private static String translateRole(String role) {
        if (role == null) return "Membro";
        return switch (role.toUpperCase()) {
            case "OWNER" -> "Proprietário";
            case "ADMIN" -> "Administrador";
            case "MANAGER" -> "Gerente";
            case "STAFF" -> "Profissional / Atendimento";
            case "VIEWER" -> "Visualizador";
            default -> role;
        };
    }
}

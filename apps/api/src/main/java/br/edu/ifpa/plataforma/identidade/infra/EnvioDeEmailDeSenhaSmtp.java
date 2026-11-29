package br.edu.ifpa.plataforma.identidade.infra;

import br.edu.ifpa.plataforma.compartilhado.PlataformaProperties;
import br.edu.ifpa.plataforma.identidade.aplicacao.EnvioDeEmailDeSenha;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.net.URI;

// Assíncrono para que o tempo de resposta não revele se houve envio (RN-03).
@Component
class EnvioDeEmailDeSenhaSmtp implements EnvioDeEmailDeSenha {

    private static final Logger log = LoggerFactory.getLogger(EnvioDeEmailDeSenhaSmtp.class);

    private final JavaMailSender mailSender;
    private final PlataformaProperties plataforma;

    EnvioDeEmailDeSenhaSmtp(JavaMailSender mailSender, PlataformaProperties plataforma) {
        this.mailSender = mailSender;
        this.plataforma = plataforma;
    }

    @Async
    @Override
    public void enviarLinkDeRecuperacao(String destinatario, URI linkDeRecuperacao) {
        enviar(destinatario, "Recuperação de senha na Plataforma", """
                Olá!

                Recebemos um pedido para redefinir a senha da sua conta na Plataforma.
                Para escolher uma senha nova, acesse o link abaixo em até 30 minutos:

                %s

                Se você não fez esse pedido, ignore esta mensagem: sua senha continua a mesma.
                """.formatted(linkDeRecuperacao));
    }

    @Async
    @Override
    public void avisarSenhaAlterada(String destinatario) {
        enviar(destinatario, "Sua senha na Plataforma foi alterada", """
                Olá!

                A senha da sua conta na Plataforma acabou de ser alterada, e as outras sessões
                abertas foram encerradas.

                Se foi você, não é preciso fazer nada.
                Se não foi você, procure a coordenação do seu curso o quanto antes.
                """);
    }

    private void enviar(String destinatario, String assunto, String texto) {
        var mensagem = new SimpleMailMessage();
        mensagem.setFrom(plataforma.emailRemetente());
        mensagem.setTo(destinatario);
        mensagem.setSubject(assunto);
        mensagem.setText(texto);
        try {
            mailSender.send(mensagem);
        } catch (MailException e) {
            log.warn("Falha ao enviar e-mail de senha: {}", e.getMessage());
        }
    }
}

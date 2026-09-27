package br.edu.ifpa.plataforma.identidade.infra;

import br.edu.ifpa.plataforma.compartilhado.PlataformaProperties;
import br.edu.ifpa.plataforma.identidade.aplicacao.EnvioDeEmailDeAtivacao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.net.URI;

@Component
class EnvioDeEmailDeAtivacaoSmtp implements EnvioDeEmailDeAtivacao {

    private static final Logger log = LoggerFactory.getLogger(EnvioDeEmailDeAtivacaoSmtp.class);

    private final JavaMailSender mailSender;
    private final PlataformaProperties plataforma;

    EnvioDeEmailDeAtivacaoSmtp(JavaMailSender mailSender, PlataformaProperties plataforma) {
        this.mailSender = mailSender;
        this.plataforma = plataforma;
    }

    // Assíncrono para que o tempo de resposta não revele se houve envio (RN-03).
    @Async
    @Override
    public void enviar(String destinatario, URI linkDeAtivacao) {
        var mensagem = new SimpleMailMessage();
        mensagem.setFrom(plataforma.emailRemetente());
        mensagem.setTo(destinatario);
        mensagem.setSubject("Ative sua conta na Plataforma");
        mensagem.setText("""
                Olá!

                Recebemos um pedido de cadastro na Plataforma para este e-mail institucional.
                Para ativar sua conta, acesse o link abaixo em até 30 minutos:

                %s

                Se você não fez esse pedido, ignore esta mensagem.
                """.formatted(linkDeAtivacao));
        try {
            mailSender.send(mensagem);
        } catch (MailException e) {
            log.warn("Falha ao enviar e-mail de ativação: {}", e.getMessage());
        }
    }
}

package com.bienestar.backend.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;


@Service 
public class EmailService {

    @Autowired 
    private JavaMailSender mailSender; 


    public void enviarCorreoRecuperacion(String destinatario, String urlEnlace) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(destinatario);
            helper.setSubject("Restablecimiento de Contraseña - Bienestar en Casa");

            // Plantilla HTML con botón e hipervínculo cliqueable
            String contenidoHtml = """
                <div style="font-family: Arial, sans-serif; padding: 20px; color: #333; max-width: 500px; margin: auto;">
                    <h2 style="color: #007bff;">Recuperación de Contraseña</h2>
                    <p>Has solicitado restablecer tu contraseña en <strong>Bienestar en Casa</strong>.</p>
                    <p>Haz clic en el siguiente botón para ingresar tu nueva contraseña:</p>
                    
                    <div style="text-align: center; margin: 30px 0;">
                        <a href="%s" target="_blank" style="background-color: #007bff; color: white; padding: 12px 24px; text-decoration: none; border-radius: 5px; font-weight: bold; display: inline-block;">
                            Restablecer Contraseña
                        </a>
                    </div>
                    
                    <p>Si el botón no abre automáticamente, puedes copiar y pegar este enlace en tu navegador:</p>
                    <p><a href="%s" target="_blank">%s</a></p>
                    
                    <hr style="margin-top: 30px; border: none; border-top: 1px solid #eee;">
                    <p style="font-size: 0.8rem; color: #777;">Si no realizaste esta solicitud, puedes ignorar este correo.</p>
                </div>
            """.formatted(urlEnlace, urlEnlace, urlEnlace);

            // El segundo argumento 'true' habilita la renderización de HTML
            helper.setText(contenidoHtml, true);

            mailSender.send(message);
            System.out.println(" Correo HTML enviado con éxito");

        } catch (MessagingException e) {
            System.err.println(" Error al enviar el correo HTML: " + e.getMessage());
        }
    }

}

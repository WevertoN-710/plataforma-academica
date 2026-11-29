package br.edu.ifpa.plataforma.compartilhado;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Resposta de qualquer falha não tratada, em Problem Details. Texto fixo por status: a
 * exceção vai só para o log. Substitui o controlador padrão do Spring Boot, que responde em
 * outro formato.
 */
@RestController
class ErroController implements ErrorController {

    @RequestMapping("${spring.web.error.path:/error}")
    ResponseEntity<Map<String, Object>> erro(HttpServletRequest request) {
        HttpStatus status = statusDoErro(request);
        var corpo = new LinkedHashMap<String, Object>();
        corpo.put("type", "about:blank");
        corpo.put("title", status.getReasonPhrase());
        corpo.put("status", status.value());
        corpo.put("detail", status.is5xxServerError()
                ? "Erro interno. Tente novamente mais tarde."
                : "Não foi possível atender ao pedido.");
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(corpo);
    }

    // Sem o status não houve falha: alguém autenticado pediu /error diretamente.
    private static HttpStatus statusDoErro(HttpServletRequest request) {
        if (!(request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE) instanceof Integer codigo)) {
            return HttpStatus.NOT_FOUND;
        }
        HttpStatus status = HttpStatus.resolve(codigo);
        return status == null ? HttpStatus.INTERNAL_SERVER_ERROR : status;
    }
}

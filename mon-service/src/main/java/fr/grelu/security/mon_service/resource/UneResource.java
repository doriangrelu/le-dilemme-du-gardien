package fr.grelu.security.mon_service.resource;

import fr.grelu.security.mon_service.configuration.principal.GatewayAuthentication;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UneResource {

    @GetMapping("/a")
    public ResponseEntity<GatewayAuthentication> a(final GatewayAuthentication principal) {
        return ResponseEntity.ok(principal);
    }

    @GetMapping("/b")
    public ResponseEntity<GatewayAuthentication> b(final GatewayAuthentication principal) {
        return ResponseEntity.ok(principal);
    }


    @GetMapping("/c")
    public ResponseEntity<GatewayAuthentication> c(final GatewayAuthentication principal) {
        return ResponseEntity.ok(principal);
    }

}

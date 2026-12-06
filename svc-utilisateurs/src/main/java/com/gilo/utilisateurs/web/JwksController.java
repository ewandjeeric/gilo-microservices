package com.gilo.utilisateurs.web;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gilo.utilisateurs.service.CleSignature;

/** Clés publiques de vérification des jetons, lues par la passerelle et les autres services. */
@RestController
class JwksController {

    private final CleSignature cle;

    JwksController(CleSignature cle) {
        this.cle = cle;
    }

    @GetMapping("/.well-known/jwks.json")
    ResponseEntity<Map<String, Object>> jwks() {
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(5, TimeUnit.MINUTES))
                .body(cle.publiques().toJSONObject());
    }
}

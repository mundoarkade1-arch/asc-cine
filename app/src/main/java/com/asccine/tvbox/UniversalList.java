package com.asccine.tvbox;

import android.content.Context;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * "Lista universal": a lista que já vem com o app, para ele sair funcionando.
 *
 * O endereço NÃO está no código nem no GitHub. Ele entra só na hora de compilar, vindo do
 * Secret UNIVERSAL_LIST_URL do GitHub Actions, e vai para o arquivo assets/u.dat (embaralhado).
 * Esse endereço é o de uma "ponte" (Cloudflare Worker) que guarda o endereço verdadeiro
 * como segredo. Sem o Secret, o app sai sem lista universal e pede o login normal.
 *
 * Nunca mostrar nem registrar em log o endereço lido aqui.
 */
final class UniversalList {

    private static final String ASSET = "u.dat";
    /** Mesma chave do passo "Embutir a lista universal" em .github/workflows/apk.yml. */
    private static final byte[] KEY = "ASC-Cine-u1".getBytes(StandardCharsets.UTF_8);

    private UniversalList() {
    }

    /** Este app foi compilado com uma lista universal? */
    static boolean available(Context ctx) {
        return read(ctx) != null;
    }

    /**
     * Salva a lista universal como login do aparelho (lista M3U).
     * Não faz rede. Devolve false se este app não tem lista universal.
     */
    static boolean install(Context ctx) {
        String url = read(ctx);
        if (url == null) {
            return false;
        }
        CredentialStore.save(ctx, new CredentialStore.Credentials(
                CredentialStore.MODE_M3U, "", "", "", url));
        Catalog.invalidate();
        return true;
    }

    private static String read(Context ctx) {
        try (InputStream in = ctx.getAssets().open(ASSET)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[512];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            byte[] d = Base64.decode(out.toByteArray(), Base64.DEFAULT);
            for (int i = 0; i < d.length; i++) {
                d[i] = (byte) (d[i] ^ KEY[i % KEY.length]);
            }
            String s = new String(d, StandardCharsets.UTF_8).trim();
            return s.startsWith("https://") ? s : null;
        } catch (Exception e) {
            return null;
        }
    }
}

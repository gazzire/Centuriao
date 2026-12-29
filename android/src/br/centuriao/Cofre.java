package br.centuriao;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Cifra as chaves guardadas no aparelho usando o Keystore do Android (AES/GCM).
 * É o equivalente real, dentro do Android, do que o Windows faz com CryptProtectData:
 * a chave de cifragem nunca sai do hardware/keystore do aparelho.
 */
public class Cofre {

    private static final String ALIAS = "centuriao_chave_mestra";

    private static SecretKey chave() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(ALIAS)) {
            return (SecretKey) ks.getKey(ALIAS, null);
        }
        KeyGenerator gerador = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        gerador.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return gerador.generateKey();
    }

    public static String cifrar(String texto) throws Exception {
        if (texto == null) texto = "";
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, chave());
        byte[] iv = c.getIV();
        byte[] cifrado = c.doFinal(texto.getBytes("UTF-8"));
        byte[] junto = new byte[iv.length + cifrado.length];
        System.arraycopy(iv, 0, junto, 0, iv.length);
        System.arraycopy(cifrado, 0, junto, iv.length, cifrado.length);
        return Base64.encodeToString(junto, Base64.NO_WRAP);
    }

    public static String decifrar(String base64) {
        try {
            byte[] junto = Base64.decode(base64, Base64.NO_WRAP);
            byte[] iv = new byte[12];
            System.arraycopy(junto, 0, iv, 0, 12);
            byte[] cifrado = new byte[junto.length - 12];
            System.arraycopy(junto, 12, cifrado, 0, cifrado.length);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, chave(), new GCMParameterSpec(128, iv));
            return new String(c.doFinal(cifrado), "UTF-8");
        } catch (Exception erro) {
            return "";
        }
    }
}

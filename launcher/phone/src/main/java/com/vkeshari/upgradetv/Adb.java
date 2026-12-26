package com.vkeshari.upgradetv;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;

/** The small part of the ADB protocol needed to install and start an app on a TV over Wi-Fi (port 5555). */
final class Adb implements Closeable {
    private static final int CNXN = 0x4e584e43, AUTH = 0x48545541, OPEN = 0x4e45504f,
            OKAY = 0x59414b4f, WRTE = 0x45545257, CLSE = 0x45534c43;
    private static final byte[] SHA1_PREFIX = {0x30, 0x21, 0x30, 0x09, 0x06, 0x05, 0x2b, 0x0e, 0x03, 0x02, 0x1a,
            0x05, 0x00, 0x04, 0x14};

    private static final class Message {
        int command, arg0, arg1;
        byte[] data;
    }

    private final Socket socket = new Socket();
    private DataInputStream in;
    private OutputStream out;
    private int maxData = 4096;
    private int nextId = 1;

    static Adb connect(Context context, String host) throws IOException, GeneralSecurityException {
        Adb adb = new Adb();
        try {
            adb.handshake(context, host);
            return adb;
        } catch (IOException | GeneralSecurityException e) {
            adb.close();
            throw e;
        }
    }

    private void handshake(Context context, String host) throws IOException, GeneralSecurityException {
        socket.connect(new InetSocketAddress(host, 5555), 8000);
        socket.setSoTimeout(60000);
        in = new DataInputStream(socket.getInputStream());
        out = socket.getOutputStream();
        send(CNXN, 0x01000000, 4096, "host::\0".getBytes("UTF-8"));
        SharedPreferences prefs = context.getSharedPreferences("adb", Context.MODE_PRIVATE);
        PrivateKey key;
        BigInteger modulus;
        if (prefs.contains("key")) {
            key = KeyFactory.getInstance("RSA").generatePrivate(
                    new PKCS8EncodedKeySpec(Base64.decode(prefs.getString("key", ""), Base64.DEFAULT)));
            modulus = new BigInteger(prefs.getString("modulus", ""), 16);
        } else {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            KeyPair pair = generator.generateKeyPair();
            key = pair.getPrivate();
            modulus = ((RSAPublicKey) pair.getPublic()).getModulus();
            prefs.edit().putString("key", Base64.encodeToString(key.getEncoded(), Base64.DEFAULT))
                    .putString("modulus", modulus.toString(16)).apply();
        }
        boolean signed = false;
        while (true) {
            Message m = read();
            if (m.command == CNXN) {
                maxData = Math.max(4096, Math.min(m.arg1, 65536));
                return;
            }
            if (m.command != AUTH) continue;
            if (!signed) {
                Signature signature = Signature.getInstance("NONEwithRSA");
                signature.initSign(key);
                signature.update(SHA1_PREFIX);
                signature.update(m.data);
                send(AUTH, 2, 0, signature.sign());
                signed = true;
            } else {
                // The TV now shows "Allow USB debugging?" and answers once it is accepted.
                send(AUTH, 3, 0, publicKey(modulus));
            }
        }
    }

    /** Android's own encoding of an RSA public key, as adbd expects it. */
    private static byte[] publicKey(BigInteger n) throws IOException {
        BigInteger word = BigInteger.ONE.shiftLeft(32);
        ByteBuffer b = ByteBuffer.allocate(524).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(64);
        b.putInt(word.subtract(n.mod(word).modInverse(word)).intValue());
        putLittle(b, n);
        putLittle(b, BigInteger.ONE.shiftLeft(4096).mod(n));
        b.putInt(65537);
        return (Base64.encodeToString(b.array(), Base64.NO_WRAP) + " phone@upgradetv\0").getBytes("UTF-8");
    }

    private static void putLittle(ByteBuffer b, BigInteger value) {
        for (int i = 0; i < 256; i++) b.put(value.shiftRight(8 * i).byteValue());
    }

    /** Runs one service ("shell:..." or "exec:..."), feeding it input if given, and returns what it printed. */
    String run(String service, InputStream input, long length) throws IOException {
        int local = nextId++;
        send(OPEN, local, 0, (service + "\0").getBytes("UTF-8"));
        ByteArrayOutputStream printed = new ByteArrayOutputStream();
        int remote = 0;
        long left = input == null ? 0 : length;
        byte[] chunk = new byte[maxData];
        while (true) {
            Message m = read();
            if (m.arg1 != local) continue;
            if (m.command == WRTE) {
                printed.write(m.data);
                send(OKAY, local, m.arg0, new byte[0]);
            } else if (m.command == OKAY) {
                remote = m.arg0;
                if (left > 0) {
                    int n = input.read(chunk, 0, (int) Math.min(chunk.length, left));
                    if (n < 0) throw new IOException("File ended early");
                    left -= n;
                    byte[] part = new byte[n];
                    System.arraycopy(chunk, 0, part, 0, n);
                    send(WRTE, local, remote, part);
                }
            } else if (m.command == CLSE) {
                if (remote != 0) send(CLSE, local, remote, new byte[0]);
                return printed.toString("UTF-8").trim();
            }
        }
    }

    private void send(int command, int arg0, int arg1, byte[] data) throws IOException {
        int sum = 0;
        for (byte x : data) sum += x & 0xff;
        ByteBuffer b = ByteBuffer.allocate(24 + data.length).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(command).putInt(arg0).putInt(arg1).putInt(data.length).putInt(sum).putInt(~command).put(data);
        out.write(b.array());
        out.flush();
    }

    private Message read() throws IOException {
        byte[] header = new byte[24];
        in.readFully(header);
        ByteBuffer b = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);
        Message m = new Message();
        m.command = b.getInt();
        m.arg0 = b.getInt();
        m.arg1 = b.getInt();
        int length = b.getInt();
        if (length < 0 || length > 1 << 20) throw new IOException("Bad reply from TV");
        m.data = new byte[length];
        in.readFully(m.data);
        return m;
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}

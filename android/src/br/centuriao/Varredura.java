package br.centuriao;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.InputStreamReader;
import java.net.ConnectException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** Acha os aparelhos da própria rede local (faixa /24). Só testa conexão e lê o nome do serviço. */
public class Varredura {

    static final int[] PORTAS = {80, 443, 554, 8000, 8080, 8554, 8899, 34567, 37777};
    static final int[] PORTAS_DE_CAMERA = {554, 8554, 8899, 34567, 37777};

    public static class Aparelho {
        public final String endereco;
        public final List<Integer> portas = Collections.synchronizedList(new ArrayList<Integer>());
        public volatile boolean respondeuComoCamera;
        public volatile String servico = "";
        public volatile String mac = "";
        public volatile String fabricante = "";
        public volatile boolean novoDesdeAUltimaVez = false;

        Aparelho(String endereco) { this.endereco = endereco; }

        public boolean pareceCamera() {
            if (respondeuComoCamera) return true;
            synchronized (portas) {
                for (int p : portas) for (int c : PORTAS_DE_CAMERA) if (p == c) return true;
            }
            return false;
        }

        int numero() { return Integer.parseInt(endereco.substring(endereco.lastIndexOf('.') + 1)); }
    }

    /** Endereço IPv4 privado deste aparelho na rede local, ou null. Wi-Fi tem preferência. */
    public static String meuEndereco() throws Exception {
        String reserva = null;
        for (NetworkInterface placa : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            if (!placa.isUp() || placa.isLoopback() || placa.isVirtual() || placa.isPointToPoint()) continue;
            for (InetAddress e : Collections.list(placa.getInetAddresses())) {
                if (e instanceof Inet4Address && e.isSiteLocalAddress()) {
                    if (placa.getName().startsWith("wlan")) return e.getHostAddress();
                    if (reserva == null || e.getHostAddress().startsWith("192.168.")) reserva = e.getHostAddress();
                }
            }
        }
        return reserva;
    }

    public static List<Aparelho> procurar(final String meu) throws Exception {
        final String base = meu.substring(0, meu.lastIndexOf('.') + 1);
        final ConcurrentHashMap<String, Aparelho> achados = new ConcurrentHashMap<>();
        final ExecutorService fila = Executors.newFixedThreadPool(64);
        fila.execute(new Runnable() { public void run() { perguntarCameras(meu, base, achados); } });
        for (int i = 1; i < 255; i++) {
            final String ip = base + i;
            if (ip.equals(meu)) continue;
            fila.execute(new Runnable() { public void run() {
                if (respondeAoPing(ip)) obter(achados, ip);
            } });
            for (final int porta : PORTAS) {
                fila.execute(new Runnable() { public void run() {
                    Socket s = new Socket();
                    try {
                        s.connect(new InetSocketAddress(ip, porta), 700);
                        Aparelho a = obter(achados, ip);
                        a.portas.add(porta);
                        if (porta == 80 || porta == 8080) lerServico(s, ip, a);
                    } catch (ConnectException recusou) {
                        // porta fechada, mas há um aparelho ali
                        if (String.valueOf(recusou.getMessage()).toLowerCase().contains("refused")) obter(achados, ip);
                    } catch (Exception semResposta) {
                        // nada nesse endereço
                    } finally {
                        try { s.close(); } catch (Exception ignorado) { }
                    }
                } });
            }
        }
        fila.shutdown();
        fila.awaitTermination(90, TimeUnit.SECONDS);
        Map<String, String> arp = lerArp();
        for (Aparelho a : achados.values()) {
            String m = arp.get(a.endereco);
            if (m != null) a.mac = m;
        }
        List<Aparelho> lista = new ArrayList<Aparelho>(achados.values());
        Collections.sort(lista, new Comparator<Aparelho>() {
            public int compare(Aparelho a, Aparelho b) {
                if (a.pareceCamera() != b.pareceCamera()) return a.pareceCamera() ? -1 : 1;
                return Integer.valueOf(a.numero()).compareTo(b.numero());
            }
        });
        return lista;
    }

    /** Acha quem está ligado mas não tem nenhuma das portas testadas. */
    private static boolean respondeAoPing(String ip) {
        boolean windows = System.getProperty("os.name", "").startsWith("Windows");
        try {
            Process p = new ProcessBuilder(windows
                    ? new String[]{"ping", "-n", "1", "-w", "900", ip}
                    : new String[]{"/system/bin/ping", "-c", "1", "-W", "1", ip}).redirectErrorStream(true).start();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String linha;
                boolean respondeu = false;
                while ((linha = r.readLine()) != null) if (linha.toLowerCase().contains("ttl=")) respondeu = true;
                return respondeu;
            } finally {
                p.destroy();
            }
        } catch (Exception semPing) {
            return false;
        }
    }

    /** Lê a tabela ARP do sistema (endereço IP -> endereço MAC) dos aparelhos que já responderam na rede. */
    private static Map<String, String> lerArp() {
        Map<String, String> mapa = new HashMap<String, String>();
        try (BufferedReader r = new BufferedReader(new FileReader("/proc/net/arp"))) {
            String linha = r.readLine(); // cabeçalho
            while ((linha = r.readLine()) != null) {
                String[] p = linha.trim().split("\\s+");
                if (p.length < 4) continue;
                String ip = p[0], mac = p[3];
                if (mac != null && !mac.equals("00:00:00:00:00:00")) mapa.put(ip, mac.toUpperCase());
            }
        } catch (Exception semArp) {
            // sem acesso à tabela ARP neste aparelho; segue sem fabricante
        }
        return mapa;
    }

    private static Aparelho obter(ConcurrentHashMap<String, Aparelho> achados, String ip) {
        achados.putIfAbsent(ip, new Aparelho(ip));
        return achados.get(ip);
    }

    private static void lerServico(Socket s, String ip, Aparelho a) {
        try {
            s.setSoTimeout(900);
            s.getOutputStream().write(("HEAD / HTTP/1.0\r\nHost: " + ip + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
            BufferedReader r = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.ISO_8859_1));
            for (int i = 0; i < 30; i++) {
                String linha = r.readLine();
                if (linha == null || linha.isEmpty()) break;
                if (linha.toLowerCase().startsWith("server:")) {
                    String nome = linha.substring(7).trim();
                    a.servico = nome.length() > 60 ? nome.substring(0, 60) : nome;
                }
            }
        } catch (Exception ignorado) {
            // o aparelho não disse o nome do serviço
        }
    }

    /** Chamado padrão de câmeras na rede local: quem responde se apresenta como equipamento de vídeo. */
    private static void perguntarCameras(String meu, String base, ConcurrentHashMap<String, Aparelho> achados) {
        String pedido = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<e:Envelope xmlns:e=\"http://www.w3.org/2003/05/soap-envelope\""
                + " xmlns:w=\"http://schemas.xmlsoap.org/ws/2004/08/addressing\""
                + " xmlns:d=\"http://schemas.xmlsoap.org/ws/2005/04/discovery\""
                + " xmlns:dn=\"http://www.onvif.org/ver10/network/wsdl\">"
                + "<e:Header><w:MessageID>uuid:" + UUID.randomUUID() + "</w:MessageID>"
                + "<w:To e:mustUnderstand=\"true\">urn:schemas-xmlsoap-org:ws:2005:04:discovery</w:To>"
                + "<w:Action e:mustUnderstand=\"true\">http://schemas.xmlsoap.org/ws/2005/04/discovery/Probe</w:Action>"
                + "</e:Header><e:Body><d:Probe><d:Types>dn:NetworkVideoTransmitter</d:Types></d:Probe></e:Body></e:Envelope>";
        DatagramSocket s = null;
        try {
            s = new DatagramSocket(new InetSocketAddress(meu, 0));
            byte[] dados = pedido.getBytes(StandardCharsets.UTF_8);
            s.send(new DatagramPacket(dados, dados.length, InetAddress.getByName("239.255.255.250"), 3702));
            s.setSoTimeout(1000);
            long fim = System.currentTimeMillis() + 4000;
            byte[] caixa = new byte[8192];
            while (System.currentTimeMillis() < fim) {
                try {
                    DatagramPacket resposta = new DatagramPacket(caixa, caixa.length);
                    s.receive(resposta);
                    String ip = resposta.getAddress().getHostAddress();
                    if (ip.startsWith(base)) obter(achados, ip).respondeuComoCamera = true;
                } catch (SocketTimeoutException esperando) {
                    // continua até o fim do prazo
                }
            }
        } catch (Exception semChamado) {
            // a busca por conexão continua valendo
        } finally {
            if (s != null) s.close();
        }
    }
}

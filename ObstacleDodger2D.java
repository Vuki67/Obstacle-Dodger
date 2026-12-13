package obstacledodger;
import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Queue;
import java.util.Random;

// Glavna klasa 2D igrice sa izborom 4 igrača, uklanjanjem pozadine i ujednačavanjem dimenzija slika
public class ObstacleDodger2D extends JPanel implements ActionListener, KeyListener {

    private enum StanjeIgre {
        IZBOR_IGRACA,
        IGRA_U_TOKU,
        KRAJ_IGRE
    }

    // Dimenzije prozora igrice
    private static final int SIRINA_PROZORA = 520;
    private static final int VISINA_PROZORA = 650;
    private static final int INTERVAL_TAJMERA_MS = 16; // Približno 60 frejmova u sekundi
    private static final int BROJ_IGRACA = 4;

    // Prag osvetljenosti R, G, B kanala za prepoznavanje crne pozadine na ivicama (0-255)
    private static final int PRAG_CRNE_POZADINE = 25;

    // Nazivi fajlova igrača
    private static final String[] PUTANJE_DO_IGRACA = {
        "Jug.jpg",
        "Pavle.jpg",
        "Vuk.jpg",
        "Artem.jpg"
    };

    // Nazivi igrača prikazani na ekranu za izbor
    private static final String[] NAZIVI_IGRACA = {
        "Jug",
        "Pavle",
        "Vuk",
        "Artem"
    };

    // Rezervne boje ako fajl slike nije pronađen
    private static final Color[] REZERVNE_BOJE_IGRACA = {
        new Color(60, 170, 255),
        new Color(80, 220, 140),
        new Color(255, 165, 50),
        new Color(200, 110, 255)
    };

    // Parametri igrača
    private int igracX = SIRINA_PROZORA / 2 - 26;
    private final int igracY = VISINA_PROZORA - 92;
    private final int IGRAC_SIRINA = 52;
    private final int IGRAC_VISINA = 52;
    private final int BRZINA_IGRACA = 7;

    // Stanje pritisnutih tastera za kretanje
    private boolean levoPritisnuto = false;
    private boolean desnoPritisnuto = false;

    // Izabrani igrač i učitane slike ujednačene dimenzije
    private int izabraniIgracIndeks = 0;
    private BufferedImage[] slikeIgraca;

    // Životi, invincibility (1 sekunda) i treperenje (2 sekunde), vremena u milisekundama
    private static final int POCETNI_ZIVOTI = 3;
    private static final long TRAJANJE_INVINCIBILITY_MS = 1000L;
    private static final long TRAJANJE_TREPERENJA_MS = 2000L;
    private static final long PERIOD_TREPERENJA_MS = 100L;

    private int zivoti = POCETNI_ZIVOTI;
    private long krajInvincibilityVremeMs = 0L;
    private long krajTreperenjaVremeMs = 0L;

    // Prepreke i brojač izbegnutih prepreka
    private ArrayList<Rectangle> prepreke;
    private int osnovnaBrzinaPrepreka = 4;
    private int brzinaPrepreka = osnovnaBrzinaPrepreka;
    private int brojacFrejmovaPrepreke = 0;
    private int izbegnutoPrepreka = 0;

    // Coinsi i ubrzanje prepreka na svakih 10 coinsa
    private ArrayList<Rectangle> coinsi;
    private int brojacFrejmovaCoinsa = 0;
    private int brojCoinsa = 0;
    private int poslednjiNivoUbrzanja = 0;

    // Pomoćni objekti petlje igrice
    private Timer tajmer;
    private Random nasumicno;
    private StanjeIgre stanjeIgre = StanjeIgre.IZBOR_IGRACA;

    public ObstacleDodger2D() {
        setPreferredSize(new Dimension(SIRINA_PROZORA, VISINA_PROZORA));
        setBackground(new Color(24, 26, 33));
        setFocusable(true);
        addKeyListener(this);

        prepreke = new ArrayList<>();
        coinsi = new ArrayList<>();
        nasumicno = new Random();
        slikeIgraca = new BufferedImage[BROJ_IGRACA];

        ucitajSveIgrace();

        tajmer = new Timer(INTERVAL_TAJMERA_MS, this);
        tajmer.start();
    }

    // Učitava sva 4 igrača, iseca crnu pozadinu sa ivica i ujednačava dimenzije
    private void ucitajSveIgrace() {
        for (int i = 0; i < BROJ_IGRACA; i++) {
            BufferedImage ucitanaSlika = ucitajSlikaSaDisk(PUTANJE_DO_IGRACA[i]);
            if (ucitanaSlika != null) {
                BufferedImage isecenaSlika = isjeciCrniFonSaIvica(ucitanaSlika);
                slikeIgraca[i] = normalizujVelicinuIgraca(isecenaSlika, IGRAC_SIRINA, IGRAC_VISINA);
            } else {
                slikeIgraca[i] = null;
            }
        }
    }

    // Traži fajl slike na disku ili u classpath-u
    private BufferedImage ucitajSlikaSaDisk(String nazivFajla) {
        String baza = nazivFajla.contains(".")
                ? nazivFajla.substring(0, nazivFajla.lastIndexOf('.'))
                : nazivFajla;

        String[] imenaZaProbati = {
            nazivFajla,
            baza + ".jpg",
            baza + ".jpeg",
            baza + ".png"
        };

        String[] folderi = {
            "",
            "src" + File.separator,
            "src" + File.separator + "obstacledodger" + File.separator,
            "obstacledodger" + File.separator,
            "bin" + File.separator,
            "bin" + File.separator + "obstacledodger" + File.separator
        };

        for (String folder : folderi) {
            for (String ime : imenaZaProbati) {
                File fajl = new File(folder + ime);
                if (fajl.exists() && fajl.isFile()) {
                    try {
                        BufferedImage img = ImageIO.read(fajl);
                        if (img != null) {
                            return img;
                        }
                    } catch (IOException ex) {
                        System.err.println("Greška pri čitanju fajla " + fajl.getPath() + ": " + ex.getMessage());
                    }
                }
            }
        }

        String[] resursPutanje = {
            "/" + nazivFajla,
            "/obstacledodger/" + nazivFajla
        };
        for (String putanja : resursPutanje) {
            java.net.URL url = getClass().getResource(putanja);
            if (url != null) {
                try {
                    BufferedImage img = ImageIO.read(url);
                    if (img != null) {
                        return img;
                    }
                } catch (IOException ex) {
                    System.err.println("Greška pri čitanju resursa " + url + ": " + ex.getMessage());
                }
            }
        }

        return null;
    }

    // Proverava da li piksel pripada crnoj pozadini
    private boolean jeCrniPiksel(int argb) {
        int r = (argb >> 16) & 0xff;
        int g = (argb >> 8) & 0xff;
        int b = argb & 0xff;
        return r <= PRAG_CRNE_POZADINE && g <= PRAG_CRNE_POZADINE && b <= PRAG_CRNE_POZADINE;
    }

    // Pretraga u širinu od ivica slike čini providnom povezanu crnu pozadinu
    private BufferedImage isjeciCrniFonSaIvica(BufferedImage izvornaSlika) {
        int sirina = izvornaSlika.getWidth();
        int visina = izvornaSlika.getHeight();
        BufferedImage rezultat = new BufferedImage(sirina, visina, BufferedImage.TYPE_INT_ARGB);

        for (int y = 0; y < visina; y++) {
            for (int x = 0; x < sirina; x++) {
                rezultat.setRGB(x, y, izvornaSlika.getRGB(x, y));
            }
        }

        boolean[][] posjeceno = new boolean[visina][sirina];
        Queue<Point> red = new ArrayDeque<>();

        for (int x = 0; x < sirina; x++) {
            dodajAkoJeCrniFon(rezultat, posjeceno, red, x, 0);
            dodajAkoJeCrniFon(rezultat, posjeceno, red, x, visina - 1);
        }
        for (int y = 0; y < visina; y++) {
            dodajAkoJeCrniFon(rezultat, posjeceno, red, 0, y);
            dodajAkoJeCrniFon(rezultat, posjeceno, red, sirina - 1, y);
        }

        int[] dx = {1, -1, 0, 0};
        int[] dy = {0, 0, 1, -1};

        while (!red.isEmpty()) {
            Point p = red.poll();
            rezultat.setRGB(p.x, p.y, 0x00000000);

            for (int dir = 0; dir < 4; dir++) {
                int nx = p.x + dx[dir];
                int ny = p.y + dy[dir];
                if (nx >= 0 && nx < sirina && ny >= 0 && ny < visina) {
                    dodajAkoJeCrniFon(rezultat, posjeceno, red, nx, ny);
                }
            }
        }

        return rezultat;
    }

    private void dodajAkoJeCrniFon(BufferedImage slika, boolean[][] posjeceno, Queue<Point> red, int x, int y) {
        if (posjeceno[y][x]) {
            return;
        }
        posjeceno[y][x] = true;
        if (jeCrniPiksel(slika.getRGB(x, y))) {
            red.add(new Point(x, y));
        }
    }

    // Skalira i centrirano odseca sliku na tačne dimenzije sirina x visina bez istezanja
    private BufferedImage normalizujVelicinuIgraca(BufferedImage izvor, int sirina, int visina) {
        double razmeraSirina = (double) sirina / izvor.getWidth();
        double razmeraVisina = (double) visina / izvor.getHeight();
        double faktor = Math.max(razmeraSirina, razmeraVisina);

        int novaSirina = (int) Math.round(izvor.getWidth() * faktor);
        int novaVisina = (int) Math.round(izvor.getHeight() * faktor);

        int offsetX = (sirina - novaSirina) / 2;
        int offsetY = (visina - novaVisina) / 2;

        BufferedImage rezultat = new BufferedImage(sirina, visina, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = rezultat.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.drawImage(izvor, offsetX, offsetY, novaSirina, novaVisina, null);
        g2d.dispose();

        return rezultat;
    }

    private void zapocniIgru() {
        igracX = SIRINA_PROZORA / 2 - IGRAC_SIRINA / 2;
        levoPritisnuto = false;
        desnoPritisnuto = false;

        zivoti = POCETNI_ZIVOTI;
        krajInvincibilityVremeMs = 0L;
        krajTreperenjaVremeMs = 0L;

        prepreke.clear();
        coinsi.clear();
        brzinaPrepreka = osnovnaBrzinaPrepreka;
        brojacFrejmovaPrepreke = 0;
        brojacFrejmovaCoinsa = 0;
        izbegnutoPrepreka = 0;
        brojCoinsa = 0;
        poslednjiNivoUbrzanja = 0;

        stanjeIgre = StanjeIgre.IGRA_U_TOKU;
        tajmer.start();
        repaint();
    }

    private void vratiNaIzborIgraca() {
        levoPritisnuto = false;
        desnoPritisnuto = false;
        prepreke.clear();
        coinsi.clear();
        stanjeIgre = StanjeIgre.IZBOR_IGRACA;
        tajmer.start();
        repaint();
    }

    private boolean jeInvincible(long trenutnoVremeMs) {
        return trenutnoVremeMs < krajInvincibilityVremeMs;
    }

    private boolean treperi(long trenutnoVremeMs) {
        return trenutnoVremeMs < krajTreperenjaVremeMs;
    }

    private void azurirajBrzinuPremaCoinsima() {
        int trenutniNivo = brojCoinsa / 10;
        if (trenutniNivo > poslednjiNivoUbrzanja) {
            int razlikaNivoa = trenutniNivo - poslednjiNivoUbrzanja;
            brzinaPrepreka += razlikaNivoa;
            poslednjiNivoUbrzanja = trenutniNivo;
        }
    }

    private void obradiUdaracPrepreke(long trenutnoVremeMs) {
        if (jeInvincible(trenutnoVremeMs) || stanjeIgre != StanjeIgre.IGRA_U_TOKU) {
            return;
        }

        zivoti--;
        krajInvincibilityVremeMs = trenutnoVremeMs + TRAJANJE_INVINCIBILITY_MS;
        krajTreperenjaVremeMs = trenutnoVremeMs + TRAJANJE_TREPERENJA_MS;

        if (zivoti <= 0) {
            zivoti = 0;
            stanjeIgre = StanjeIgre.KRAJ_IGRE;
            tajmer.stop();
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (stanjeIgre != StanjeIgre.IGRA_U_TOKU) {
            repaint();
            return;
        }

        long trenutnoVremeMs = System.currentTimeMillis();

        // 1. Horizontalno pomeranje igrača
        if (levoPritisnuto && igracX > 0) {
            igracX -= BRZINA_IGRACA;
        }
        if (desnoPritisnuto && igracX < SIRINA_PROZORA - IGRAC_SIRINA) {
            igracX += BRZINA_IGRACA;
        }

        // 2. Stvaranje novih prepreka koje padaju od gore
        brojacFrejmovaPrepreke++;
        int intervalPrepreka = Math.max(16, 36 - (brzinaPrepreka - osnovnaBrzinaPrepreka) * 2);
        if (brojacFrejmovaPrepreke >= intervalPrepreka) {
            int sirinaPrepreke = nasumicno.nextInt(65) + 35;
            int visinaPrepreke = 26;
            int xPrepreke = nasumicno.nextInt(SIRINA_PROZORA - sirinaPrepreke);
            prepreke.add(new Rectangle(xPrepreke, -visinaPrepreke, sirinaPrepreke, visinaPrepreke));
            brojacFrejmovaPrepreke = 0;
        }

        // 3. Stvaranje novih coinsa
        brojacFrejmovaCoinsa++;
        if (brojacFrejmovaCoinsa >= 55) {
            int velicinaCoina = 24;
            int xCoina = nasumicno.nextInt(SIRINA_PROZORA - velicinaCoina);
            coinsi.add(new Rectangle(xCoina, -velicinaCoina, velicinaCoina, velicinaCoina));
            brojacFrejmovaCoinsa = 0;
        }

        Rectangle hitboxIgraca = new Rectangle(igracX, igracY, IGRAC_SIRINA, IGRAC_VISINA);

        // 4. Pomeranje prepreka, provera sudara i brojanje izbegnutih prepreka
        Iterator<Rectangle> itPrepreke = prepreke.iterator();
        while (itPrepreke.hasNext()) {
            Rectangle prepreka = itPrepreke.next();
            prepreka.y += brzinaPrepreka;

            if (hitboxIgraca.intersects(prepreka)) {
                if (!jeInvincible(trenutnoVremeMs)) {
                    obradiUdaracPrepreke(trenutnoVremeMs);
                    itPrepreke.remove();
                    if (stanjeIgre == StanjeIgre.KRAJ_IGRE) {
                        break;
                    }
                    continue;
                }
            }

            if (prepreka.y > VISINA_PROZORA) {
                itPrepreke.remove();
                izbegnutoPrepreka++;
            }
        }

        // 5. Pomeranje coinsa i sakupljanje
        int brzinaCoinsa = Math.max(3, brzinaPrepreka - 1);
        Iterator<Rectangle> itCoinsi = coinsi.iterator();
        while (itCoinsi.hasNext()) {
            Rectangle coin = itCoinsi.next();
            coin.y += brzinaCoinsa;

            if (hitboxIgraca.intersects(coin)) {
                brojCoinsa++;
                azurirajBrzinuPremaCoinsima();
                itCoinsi.remove();
                continue;
            }

            if (coin.y > VISINA_PROZORA) {
                itCoinsi.remove();
            }
        }

        repaint();
    }

    // Iscrtavanje izabranog igrača ujednačene veličine i razmera
    private void nacrtajIgraca(Graphics2D g2d, int indeksIgraca, int x, int y, int sirina, int visina, boolean invincibleAktivan) {
        BufferedImage slika = (indeksIgraca >= 0 && indeksIgraca < slikeIgraca.length)
                ? slikeIgraca[indeksIgraca]
                : null;

        if (slika != null) {
            g2d.drawImage(slika, x, y, sirina, visina, null);
        } else {
            g2d.setColor(REZERVNE_BOJE_IGRACA[indeksIgraca]);
            g2d.fillRoundRect(x, y, sirina, visina, 10, 10);
            g2d.setColor(Color.WHITE);
            g2d.setFont(new Font("SansSerif", Font.BOLD, 16));
            g2d.drawString("I" + (indeksIgraca + 1), x + 11, y + visina / 2 + 6);
        }

        if (invincibleAktivan) {
            g2d.setColor(new Color(120, 230, 255));
            g2d.setStroke(new BasicStroke(2f));
            g2d.drawRoundRect(x - 2, y - 2, sirina + 4, visina + 4, 12, 12);
            g2d.setStroke(new BasicStroke(1f));
        }
    }

    private void nacrtajEkranIzboraIgraca(Graphics2D g2d) {
        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("SansSerif", Font.BOLD, 34));
        g2d.drawString("IZABERI IGRACA", SIRINA_PROZORA / 2 - 135, 100);

        g2d.setFont(new Font("SansSerif", Font.PLAIN, 16));
        g2d.setColor(new Color(190, 200, 215));
        g2d.drawString("Tasteri 1-4 ili Levo/Desno za izbor", SIRINA_PROZORA / 2 - 135, 135);
        g2d.drawString("ENTER ili SPACE za početak igre", SIRINA_PROZORA / 2 - 122, 160);

        int karticaSirina = 104;
        int karticaVisina = 128;
        int razmak = 14;
        int ukupnaSirina = BROJ_IGRACA * karticaSirina + (BROJ_IGRACA - 1) * razmak;
        int pocetakX = (SIRINA_PROZORA - ukupnaSirina) / 2;
        int pocetakY = 230;

        for (int i = 0; i < BROJ_IGRACA; i++) {
            int kx = pocetakX + i * (karticaSirina + razmak);
            int ky = pocetakY;
            boolean izabran = (i == izabraniIgracIndeks);

            g2d.setColor(izabran ? new Color(45, 58, 82) : new Color(34, 38, 48));
            g2d.fillRoundRect(kx, ky, karticaSirina, karticaVisina, 12, 12);

            g2d.setColor(izabran ? new Color(120, 230, 255) : new Color(80, 88, 105));
            g2d.setStroke(new BasicStroke(izabran ? 3f : 1.5f));
            g2d.drawRoundRect(kx, ky, karticaSirina, karticaVisina, 12, 12);
            g2d.setStroke(new BasicStroke(1f));

            int previewVelicina = 64;
            int previewX = kx + (karticaSirina - previewVelicina) / 2;
            int previewY = ky + 14;
            nacrtajIgraca(g2d, i, previewX, previewY, previewVelicina, previewVelicina, false);

            g2d.setColor(Color.WHITE);
            g2d.setFont(new Font("SansSerif", Font.BOLD, 13));
            FontMetrics fm = g2d.getFontMetrics();
            String labela = (i + 1) + ". " + NAZIVI_IGRACA[i];
            int tekstX = kx + (karticaSirina - fm.stringWidth(labela)) / 2;
            g2d.drawString(labela, tekstX, ky + karticaVisina - 14);
        }

        int ucitano = 0;
        for (BufferedImage img : slikeIgraca) {
            if (img != null) {
                ucitano++;
            }
        }
        g2d.setFont(new Font("SansSerif", Font.PLAIN, 13));
        g2d.setColor(new Color(165, 175, 190));
        g2d.drawString("Učitano slika: " + ucitano + " / " + BROJ_IGRACA, 190, 415);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (stanjeIgre == StanjeIgre.IZBOR_IGRACA) {
            nacrtajEkranIzboraIgraca(g2d);
            return;
        }

        long trenutnoVremeMs = System.currentTimeMillis();

        // Coinsi
        for (Rectangle coin : coinsi) {
            g2d.setColor(new Color(255, 210, 40));
            g2d.fillOval(coin.x, coin.y, coin.width, coin.height);
            g2d.setColor(new Color(210, 150, 0));
            g2d.drawOval(coin.x, coin.y, coin.width, coin.height);
        }

        // Prepreke
        for (Rectangle prepreka : prepreke) {
            g2d.setColor(new Color(225, 65, 65));
            g2d.fillRoundRect(prepreka.x, prepreka.y, prepreka.width, prepreka.height, 6, 6);
        }

        // Igrač uz treperenje u trajanju od 2 sekunde nakon pogotka
        boolean prikaziIgraca = true;
        if (treperi(trenutnoVremeMs)) {
            long faza = (trenutnoVremeMs / PERIOD_TREPERENJA_MS) % 2;
            prikaziIgraca = (faza == 0);
        }

        if (prikaziIgraca) {
            nacrtajIgraca(
                g2d,
                izabraniIgracIndeks,
                igracX,
                igracY,
                IGRAC_SIRINA,
                IGRAC_VISINA,
                jeInvincible(trenutnoVremeMs)
            );
        }

        // HUD panel sa podacima
        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("SansSerif", Font.BOLD, 18));
        g2d.drawString("Životi: " + zivoti + " / " + POCETNI_ZIVOTI, 16, 28);
        g2d.drawString("Coinsi: " + brojCoinsa, 16, 52);
        g2d.drawString("Izbegnuto: " + izbegnutoPrepreka, 16, 76);

        g2d.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g2d.setColor(new Color(190, 200, 215));
        g2d.drawString("Brzina: " + brzinaPrepreka, SIRINA_PROZORA - 125, 28);

        if (jeInvincible(trenutnoVremeMs) && stanjeIgre == StanjeIgre.IGRA_U_TOKU) {
            g2d.setColor(new Color(120, 230, 255));
            g2d.setFont(new Font("SansSerif", Font.BOLD, 14));
            g2d.drawString("INVINCIBLE", SIRINA_PROZORA - 125, 50);
        }

        if (stanjeIgre == StanjeIgre.KRAJ_IGRE) {
            g2d.setColor(new Color(0, 0, 0, 195));
            g2d.fillRect(0, 0, SIRINA_PROZORA, VISINA_PROZORA);

            g2d.setColor(Color.WHITE);
            g2d.setFont(new Font("SansSerif", Font.BOLD, 38));
            g2d.drawString("KRAJ IGRE", SIRINA_PROZORA / 2 - 108, VISINA_PROZORA / 2 - 65);

            g2d.setFont(new Font("SansSerif", Font.PLAIN, 20));
            g2d.drawString("Izbegnuto prepreka: " + izbegnutoPrepreka, SIRINA_PROZORA / 2 - 115, VISINA_PROZORA / 2 - 15);
            g2d.drawString("Sakupljeno coinsa: " + brojCoinsa, SIRINA_PROZORA / 2 - 105, VISINA_PROZORA / 2 + 18);

            g2d.setFont(new Font("SansSerif", Font.BOLD, 18));
            g2d.setColor(new Color(120, 230, 255));
            g2d.drawString("SPACE - nova igra | M - izbor igraca", SIRINA_PROZORA / 2 - 155, VISINA_PROZORA / 2 + 68);
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int kod = e.getKeyCode();

        if (stanjeIgre == StanjeIgre.IZBOR_IGRACA) {
            if (kod == KeyEvent.VK_1) {
                izabraniIgracIndeks = 0;
                repaint();
            } else if (kod == KeyEvent.VK_2) {
                izabraniIgracIndeks = 1;
                repaint();
            } else if (kod == KeyEvent.VK_3) {
                izabraniIgracIndeks = 2;
                repaint();
            } else if (kod == KeyEvent.VK_4) {
                izabraniIgracIndeks = 3;
                repaint();
            } else if (kod == KeyEvent.VK_LEFT || kod == KeyEvent.VK_A) {
                izabraniIgracIndeks = (izabraniIgracIndeks - 1 + BROJ_IGRACA) % BROJ_IGRACA;
                repaint();
            } else if (kod == KeyEvent.VK_RIGHT || kod == KeyEvent.VK_D) {
                izabraniIgracIndeks = (izabraniIgracIndeks + 1) % BROJ_IGRACA;
                repaint();
            } else if (kod == KeyEvent.VK_ENTER || kod == KeyEvent.VK_SPACE) {
                zapocniIgru();
            }
            return;
        }

        if (stanjeIgre == StanjeIgre.IGRA_U_TOKU) {
            if (kod == KeyEvent.VK_LEFT || kod == KeyEvent.VK_A) {
                levoPritisnuto = true;
            }
            if (kod == KeyEvent.VK_RIGHT || kod == KeyEvent.VK_D) {
                desnoPritisnuto = true;
            }
        } else if (stanjeIgre == StanjeIgre.KRAJ_IGRE) {
            if (kod == KeyEvent.VK_SPACE) {
                zapocniIgru();
            } else if (kod == KeyEvent.VK_M) {
                vratiNaIzborIgraca();
            }
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int kod = e.getKeyCode();
        if (kod == KeyEvent.VK_LEFT || kod == KeyEvent.VK_A) {
            levoPritisnuto = false;
        }
        if (kod == KeyEvent.VK_RIGHT || kod == KeyEvent.VK_D) {
            desnoPritisnuto = false;
        }
    }

    @Override
    public void keyTyped(KeyEvent e) {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame prozor = new JFrame("Obstacle Dodger 2D");
            ObstacleDodger2D panel = new ObstacleDodger2D();

            prozor.add(panel);
            prozor.pack();
            prozor.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            prozor.setResizable(false);
            prozor.setLocationRelativeTo(null);
            prozor.setVisible(true);
        });
    }
}
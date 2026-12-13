// Bezbedno učitavanje slika iz resursa projekta jednom pri pokretanju
private BufferedImage[] slikeLikova = new BufferedImage[4];

private void ucitajResurse() {
    try {
        slikeLikova[0] = ImageIO.read(getClass().getResource("/Artem.jpg"));
        slikeLikova[1] = ImageIO.read(getClass().getResource("/Jug.jpg"));
        slikeLikova[2] = ImageIO.read(getClass().getResource("/Pavle.jpg"));
        slikeLikova[3] = ImageIO.read(getClass().getResource("/Vuk.jpg"));
    } catch (IOException e) {
        System.err.println("Greška pri učitavanju slika: " + e.getMessage());
    }
}
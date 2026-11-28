package bi.gov.titres.croquis;

/** Point en mètres (X = Est, Y = Nord) ou en millimètres sur le dessin. */
public record Pt(double x, double y) {

    public Pt moins(Pt o) { return new Pt(x - o.x, y - o.y); }

    public Pt plus(Pt o) { return new Pt(x + o.x, y + o.y); }

    public Pt fois(double k) { return new Pt(x * k, y * k); }

    public double norme() { return Math.hypot(x, y); }

    public Pt unitaire() {
        double n = norme();
        return n == 0 ? new Pt(0, 0) : new Pt(x / n, y / n);
    }

    public double cross(Pt o) { return x * o.y - y * o.x; }

    public double dot(Pt o) { return x * o.x + y * o.y; }
}

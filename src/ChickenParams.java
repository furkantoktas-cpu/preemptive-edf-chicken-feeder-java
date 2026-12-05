
public class ChickenParams {

    public final int id;
    public final int c; //Tam doyma zamanı
    public final int t; //Tok kalma zamanı
    public final int s; //Deadline süresi

    public ChickenParams(int id, int c, int t, int s) {
        this.id = id;
        this.c = c;
        this.t = t;
        this.s = s;
    }
}

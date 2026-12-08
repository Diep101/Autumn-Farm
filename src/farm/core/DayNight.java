package farm.core;

// Quản lý thời gian và màu ngày/đêm.
public class DayNight {
    // {giờ, R, G, B, alpha}
    private static final double[][] KEYS = {
            {6.0, 255, 170, 110, 55},
            {7.5, 255, 200, 140, 0},
            {17.0, 255, 210, 150, 0},
            {18.5, 255, 130, 60, 80},
            {20.0, 70, 55, 120, 135},
            {21.5, 15, 22, 60, 178},
            {26.0, 10, 15, 50, 188}
    };

    private double hour = Const.DAY_START;
    private int day = 1;

    public void update(double dt) { hour += dt / Const.SECONDS_PER_HOUR; }

    public boolean isDayOver() { return hour >= Const.DAY_END; }

    public void nextDay() {
        day++;
        hour = Const.DAY_START;
    }

    public void reset() {
        day = 1;
        hour = Const.DAY_START;
    }

    public void setHour(double h) { hour = h; }

    public void setDay(int d) { day = d; }

    public int day() { return day; }

    public double hour() { return hour; }

    public String timeString() {
        int h = (int) hour % 24;
        int m = ((int) ((hour % 1.0) * 60)) / 10 * 10;
        return String.format("%02d:%02d", h, m);
    }

    // {r, g, b, a}
    public int[] tint() {
        double h = Math.max(KEYS[0][0], Math.min(hour, KEYS[KEYS.length - 1][0]));
        for (int i = 0; i < KEYS.length - 1; i++) {
            double[] a = KEYS[i], b = KEYS[i + 1];
            if (h >= a[0] && h <= b[0]) {
                double t = (h - a[0]) / (b[0] - a[0]);
                int[] out = new int[4];
                for (int c = 0; c < 4; c++) out[c] = (int) Math.round(a[c + 1] + (b[c + 1] - a[c + 1]) * t);
                return out;
            }
        }
        return new int[]{0, 0, 0, 0};
    }

    // mức độ tối 0->1
    public double nightFactor() { return Math.min(1.0, tint()[3] / 188.0); }
}

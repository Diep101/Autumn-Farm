package farm.gfx;

import java.awt.*;
import java.awt.image.BufferedImage;

import static farm.gfx.Sprites.*;

// Sprite giao hàng.
public final class DeliverySprites {
    private DeliverySprites(){}

    public static final int TRUCK_W = 58, TRUCK_H = 30;

    public static BufferedImage stall(){
        return cached("deliveryStall", () -> {
            BufferedImage im = make(64, 64);
            Graphics2D g = gfx(im);
            int wood = 0xA8763E, wood_D = 0x6A4220, wood_L = 0xC89658;
            g.setColor(new Color(0, 0, 0, 45));
            g.fillOval(2, 54, 60, 9);

            rect(g, wood_D, 6, 16, 4, 44);
            rect(g, wood, 6, 16, 2, 44);
            rect(g, wood_D, 54, 16, 4, 44);
            rect(g, wood, 54, 16, 2, 44);

            // bảng đơn 
            rect(g, wood_D, 12, 17, 40, 30);
            rect(g, wood_L, 13, 18, 38, 28);
            rect(g, 0xC9A06A, 15, 20, 34, 24);
            for(int i=0; i< 40; i++) dot(g, 0xB48A55, 16 + (7*i)%32, 21 +(5*i)%22);
            int [][] notes = {{17, 27, 0xFFF6E0}, {27, 21, 0xFFE9A8}, {37, 23, 0xFFF6E0}, {20, 33, 0xFFE9A8}, {31, 32, 0xFFF6E0}, {41, 33, 0xFFD0C0}};
            for(int [] n : notes){
                rect(g, 0x8A5A2A, n[0]+1, n[1]+1, 9, 9);
                rect(g, n[2], n[0], n[1], 9, 9);
                rect(g, 0x9A7A5A, n[0]+2, n[1]+3, 5, 1);
                rect(g, 0x9A7A5A, n[0]+2, n[1]+5, 4, 1);
                rect(g, 0x9A7A5A, n[0]+2, n[1]+7, 5, 1);
                dot(g, 0xD8342A, n[0]+4, n[1]);
            }
            // Mái sọc.
            for(int i=0; i<16; i++) {
                int c = i%2 ==0 ? 0x4E9A38 :0xF4EBD0, d= i%2==0 ? 0x3C7A2A : 0xD8CCDAA;
                rect(g, c, i*4, 5, 4, 10);
                rect(g, d, i*4, 14, 4, 2);
            }
            poly(g, 0x6A4A22, 0, 5, 8, 0, 56, 0, 64, 5);
            rect(g, 0x8A5A2A, 0, 4, 64, 2);
            rect(g, 0xF4EBD0, 24, 6, 16, 8);
            rect(g, 0x8A5A2A, 24, 6, 16, 1);
            rect(g, 0x8A5A2A, 24, 13, 16, 1);
            rect(g, 0xC89658, 28, 8, 8, 5);
            rect(g, 0xE8D4A0, 31, 8, 2, 5);
            rect(g, 0xE8D4A0, 28, 10, 8, 1);
            rect(g, wood, 4, 47, 56, 12);
            rect(g, wood_L, 4, 47, 56, 2);
            rect(g, wood_D, 4, 57, 56, 2);
            for(int x=10; x<58; x+=9) rect(g, wood_D, x, 50, 1, 7);
            drawCrate(g, 44, 38, 10);
            drawCrate(g, 49, 28, 9);
            drawCrate(g, 6, 40, 8);
            rect(g, 0xE8D4A0, 20, 44, 10, 3);
            rect(g, 0x9A7A5A, 22, 45, 6, 1);
            g.dispose();
            return outline(im);
        });
    }
    private static void drawCrate(Graphics2D g, int x, int y, int s){
        rect(g, 0x7A4A22, x, y, s, s);
        rect(g, 0xC89658, x+1, y+1, s-2, s-2);
        rect(g, 0x9A6A32, x+1, y+s/2, s-2, 1);
        rect(g, 0x7A4A22, x+1, y+1, 1, s-2);
        rect(g, 0x7A4A22, x+s-2, y+1, 1, s-2);
        rect(g, 0xE8D4A0, x+s/2-1, y+1, 2, s-2);
    }
    
    public static BufferedImage crate() {
        return cached("delivaryCrate", () -> {
            BufferedImage im = make(10, 10);
            Graphics2D g = gfx(im);
            drawCrate(g, 0, 0, 10);
            g.dispose();
            return outline(make10(im));
        });
    }
    private static BufferedImage make10(BufferedImage im){
        BufferedImage out = make(12, 12);
        Graphics2D g = gfx(out);
        g.drawImage(im, 1, 1, null);
        g.dispose();
        return out;
    }
    
    public static BufferedImage truck(){
        return cached("delivaryTruck", () -> {
            BufferedImage im = make(TRUCK_W, TRUCK_H);
            Graphics2D g = gfx(im);
            rect(g, 0x3A3A44, 1, 20, 56, 4);
            rect(g, 0x6A4220, 0, 9, 3, 11);
            rect(g, 0x6A4220, 34, 9, 3, 11);
            rect(g, 0x9A6A32, 1, 11, 34, 9);
            rect(g, 0xC89658, 1, 11, 34, 2);
            for(int y=14; y<20; y+=3) rect(g, 0x7A4A22, 1, y, 34, 1);
            for(int x=8; x<34; x+=9) rect(g, 0x7A4A22, x, 11, 1, 9);
            // Cabin
            rect(g, 0x3E7C2C, 37, 6, 16, 3);
            rect(g, 0x4E9A38, 37, 9, 15, 12);
            rect(g, 0x4E9A38, 52, 14, 6, 7);
            rect(g, 0x5FB048, 52, 14, 6, 2);
            rect(g, 0xBFE4F0, 40, 10, 9, 6);
            rect(g, 0xE8F6FA, 41, 11, 3, 2);
            rect(g, 0x3E7C2C, 44, 10, 1, 6);  
            rect(g, 0xF3E4C4, 37, 18, 21, 2);          
            rect(g, 0x3E7C2C, 37, 20, 21, 1);
            rect(g, 0xFFE070, 56, 15, 2, 2);          
            rect(g, 0xA0A0AA, 56, 20, 2, 3);          
            rect(g, 0x2E5A20, 46, 17, 4, 1);           
            rect(g, 0x555560, 35, 3, 2, 8);           
            rect(g, 0x888894, 35, 2, 2, 1);
            oval(g, 0x2A2A30, 4, 20, 13, 9);
            oval(g, 0x2A2A30, 40, 20, 13, 9);
            g.dispose();
            return outline(im);
        });
    }
    public static BufferedImage wheel(int frame) {
        return cached("deliveryWheel" + (frame & 1), () -> {
            BufferedImage im = make(9, 9);
            Graphics2D g = gfx(im);
            oval(g, 0x25252B, 0, 0, 9, 9);
            oval(g, 0x4A4A54, 1, 1, 7, 7);
            oval(g, 0xB8B8C2, 3, 3, 3, 3);
            if((frame & 1)==0) {
                rect(g, 0x8A8A94, 4, 1, 1, 7);
                rect(g, 0x8A8A94, 1, 4, 7, 1);
            } else {
                for(int i=1; i< 8; i++) {
                    dot(g, 0x8A8A94, i, i);
                    dot(g, 0x8A8A94, 8-i, i);
                }
            }
            oval(g, 0xB8B8C2, 3, 3, 3, 3);
            g.dispose();
            return im;
        });
    }
    
    public static BufferedImage boardIcon() {
        return cached("delivaryBoardIcon", () -> {
            BufferedImage im =make(12, 12);
            Graphics2D g= gfx(im);
            rect(g, 0x6A4220, 1, 1, 10, 9);
            rect(g, 0xC9A06A, 2, 2, 8, 7);
            rect(g, 0xFFF6E0, 3, 3, 3, 3);
            rect(g, 0xFFE9A8, 6, 4, 3, 3);
            dot(g, 0xD8342A, 4, 3);
            dot(g, 0xD8342A, 7, 4);
            rect(g, 0x6A4220, 3, 10, 1, 2);
            rect(g, 0x6A4220, 8, 10, 1, 2);
            g.dispose();
            return outline(im);
        });
    }
}
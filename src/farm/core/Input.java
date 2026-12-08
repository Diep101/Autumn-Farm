package farm.core;

import java.awt.event.*;
import java.util.Arrays;

// quản lí bàn phím, chuột và xử lí sự kiện
public class Input extends KeyAdapter implements MouseWheelListener, MouseListener, MouseMotionListener  {
    private final boolean[] down = new boolean[1024];
    private final boolean[] pressed = new boolean[1024];
    private int wheel;
    private int mouseX, mouseY;
    private boolean mouseDown, clicked;
    private boolean mouseMoved; 

    @Override
    public void keyPressed(KeyEvent e) {
        int k = e.getKeyCode();
        if (k < 0 || k >= down.length) return;
        if (!down[k]) pressed[k] = true;
        down[k] = true;
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int k = e.getKeyCode();
        if (k < 0 || k >= down.length) return;
        down[k] = false;
    }

    @Override
    public void mouseWheelMoved(MouseWheelEvent e) {
        wheel += e.getWheelRotation();
    }

    public boolean isDown(int k) { return down[k]; }

    public boolean pressed(int k) { return pressed[k]; }

    public boolean anyDown(int... ks) {
        for (int k : ks) if (down[k]) return true;
        return false;
    }

    public boolean anyPressed(int... ks) {
        for (int k : ks) if (pressed[k]) return true;
        return false;
    }

    public boolean confirm() {
        return anyPressed(KeyEvent.VK_E, KeyEvent.VK_SPACE, KeyEvent.VK_ENTER);
    }
    public boolean nextDialogue(){
        return anyPressed(KeyEvent.VK_E, KeyEvent.VK_SPACE, KeyEvent.VK_ENTER) || clicked();
    }

    public boolean cancel() { return pressed[KeyEvent.VK_ESCAPE]; }

    public boolean up() { return anyPressed(KeyEvent.VK_UP, KeyEvent.VK_W); }
    public boolean downKey() { return anyPressed(KeyEvent.VK_DOWN, KeyEvent.VK_S); }
    public boolean left() { return anyPressed(KeyEvent.VK_LEFT, KeyEvent.VK_A); }
    public boolean right() { return anyPressed(KeyEvent.VK_RIGHT, KeyEvent.VK_D); }

    public int wheel() { return wheel; }

    public void endFrame() {
        Arrays.fill(pressed, false);
        wheel = 0;
        clicked = false;
        mouseMoved = false; 
    }


    // ----- chuột / cảm ứng

    public boolean mouseMoved() { return mouseMoved; }
    
    @Override
    public void mousePressed(MouseEvent e) {
        mouseX = e.getX();
        mouseY = e.getY();
        if (e.getButton() == MouseEvent.BUTTON1) {   
            mouseDown = true;
            clicked = true;                         
        }
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        if (e.getButton() == MouseEvent.BUTTON1) mouseDown = false;
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        mouseX = e.getX();
        mouseY = e.getY();
        mouseMoved = true;
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        mouseX = e.getX();
        mouseY = e.getY();
        mouseMoved = true;
    }

    @Override public void mouseClicked(MouseEvent e) {}
    @Override public void mouseEntered(MouseEvent e) {}
    @Override public void mouseExited(MouseEvent e) {}

    public int mouseX() { return mouseX; }
    public int mouseY() { return mouseY; }
    public boolean mouseDown() { return mouseDown; }
    public boolean clicked() { return clicked; }
}

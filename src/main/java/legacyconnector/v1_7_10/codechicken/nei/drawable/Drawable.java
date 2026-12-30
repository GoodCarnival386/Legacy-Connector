package legacyconnector.v1_7_10.codechicken.nei.drawable;

/** Something of a size that can be drawn at a place, stretched where it is asked to be larger. */
public interface Drawable {
    interface Painter {
        void draw(int x, int y, int width, int height);
    }

    int getWidth();

    int getHeight();

    void draw(int x, int y, int width, int height);

    default void draw(int x, int y) {
        draw(x, y, getWidth(), getHeight());
    }

    static Drawable of(int width, int height, Painter painter) {
        return new Drawable() {
            @Override
            public int getWidth() {
                return width;
            }

            @Override
            public int getHeight() {
                return height;
            }

            @Override
            public void draw(int x, int y, int w, int h) {
                painter.draw(x, y, w, h);
            }
        };
    }

    /** All of them on top of each other, as large as the largest. */
    static Drawable stack(Drawable... layers) {
        int width = 0, height = 0;
        for (Drawable layer : layers) {
            width = Math.max(width, layer.getWidth());
            height = Math.max(height, layer.getHeight());
        }
        return of(width, height, (x, y, w, h) -> {
            for (Drawable layer : layers) layer.draw(x, y, w, h);
        });
    }
}

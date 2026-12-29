package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;

/**
 * Parchment and stitched leather: the colours and the backgrounds of the game's windows and buttons.
 * Text colours were once chosen for dark teal; {@link #ink} gives what reads the same on the sheet.
 */
final class Paper {
    private Paper(){}

    static int PARCHMENT, CARD, DULL, BRIGHT, TAN, INK, MUTED, TEAL, LEATHER, AMBER, GOOD, BAD, WATER, STRAP, HIDE;
    static final int CREAM=0xfffcf0d0, RUST=0xffae4f2a, STITCH=0xffead09a;
    private static boolean dark;
    static{palette(false);}

    /** After dark the same windows and buttons are dark, with cream words. */
    static void night(boolean now){if(now!=dark)palette(now);}
    static boolean night(){return dark;}

    /** What the player chose in the settings: by the game's clock (0), always light (1) or always dark (2). */
    static final String LOOK="hudLook";
    static void follow(GameActivity activity){
        int look=activity.getSharedPreferences("game-settings",0).getInt(LOOK,0);
        night(look==2||look==0&&activity.gameView.screen!=GameView.TITLE&&Exposure.darkness(activity.engine.hour)>.5f);
    }

    private static void palette(boolean night){
        dark=night;
        PARCHMENT=night?0xff233638:0xfff6e9c9;
        CARD=night?0xff2c4344:0xfffcf0d4;
        DULL=night?0xff1c2c2e:0xffe4d8ba;
        BRIGHT=night?0xff4c4428:0xfffbe6a8;
        TAN=night?0xff8f7648:0xffb9955c;
        LEATHER=night?0xffa57c4e:0xff8b5431;
        INK=night?0xfff3e6c4:0xff113f3a;
        MUTED=night?0xffbcb294:0xff6c5839;
        TEAL=night?0xff2d7566:0xff15514a;
        AMBER=night?0xffebb75e:0xff825307;
        GOOD=night?0xffa3d493:0xff2e682f;
        BAD=night?0xfff29b80:0xff9d361d;
        WATER=night?0xff92d8de:0xff0f5d65;
        STRAP=night?0xff5c3a24:0xff8b5431;
        HIDE=night?0xff32200f:0xff54301a;
    }

    /** The colour for text on the sheet that stands for a colour meant for a dark ground. */
    static int ink(int color){
        return switch(color){
            case Color.WHITE, 0xfff5e9cf, 0xfffff6df -> INK;
            case Color.LTGRAY, 0xffa3b3ad, 0xffc9d6c4, 0xffb4c8bd -> MUTED;
            case 0xffedc37e, 0xffefcf94, 0xffffd182 -> AMBER;
            case 0xffe5a18a, 0xfff0c3a0, 0xffe6bc9a, 0xffffb09a -> BAD;
            case 0xffb7d2a1, 0xffbddbc9, 0xff91c8ad, 0xff93bd80 -> GOOD;
            case 0xff9ddbdd -> WATER;
            default -> readable(color);
        };
    }
    private static int readable(int color){
        if(dark?Color.luminance(color)>.3f:Color.luminance(color)<.3f)return color;
        float[] hsv=new float[3];
        Color.colorToHSV(color,hsv);
        if(dark){hsv[1]*=.5f;hsv[2]=.95f;}
        else hsv[2]*=.45f;
        return Color.HSVToColor(Color.alpha(color),hsv);
    }

    /** A small slip of paper with a stitched edge. */
    static GradientDrawable slip(float density,int fill,int stroke,int radius){
        GradientDrawable slip=new GradientDrawable();
        slip.setColor(fill);
        slip.setCornerRadius(radius*density);
        slip.setStroke(Math.max(1,Math.round(1.2f*density)),stroke,4*density,2.5f*density);
        return slip;
    }

    /** A round badge. */
    static GradientDrawable badge(float density,int fill){
        GradientDrawable badge=new GradientDrawable();
        badge.setColor(fill);
        badge.setCornerRadius(20*density);
        badge.setStroke(Math.max(1,Math.round(density)),STITCH);
        return badge;
    }

    /**
     * A window: the stitched leather frame round a sheet of parchment, brass in the corners.
     * Without a sheet it is the leather strap the tabs stand on. After dark the parchment is dimmed.
     */
    static final class Frame extends Drawable {
        private final float density,border;
        private final boolean sheet;
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        private final RectF area=new RectF();

        Frame(float density,boolean sheet){
            this.density=density;this.sheet=sheet;
            border=(sheet?10:4)*density;
        }

        @Override public void draw(Canvas canvas){
            Rect bounds=getBounds();
            area.set(bounds);
            paint.setStyle(Paint.Style.FILL);paint.setPathEffect(null);
            if(sheet){
                area.inset(border*.8f,border*.8f);
                paint.setColor(Color.WHITE);
                paint.setShader(HudArt.ground("parchment",220*density));
                paint.setColorFilter(HudArt.tint("parchment"));
                canvas.drawRect(area,paint);
                paint.setShader(null);
                paint.setColorFilter(null);
                HudArt.frame(canvas,bounds,border);
                return;
            }
            float radius=16*density;
            paint.setColor(Color.WHITE);
            paint.setShader(HudArt.ground("leather",160*density));
            paint.setColorFilter(HudArt.tint("leather"));
            canvas.drawRoundRect(area,radius,radius,paint);
            paint.setShader(null);
            paint.setColorFilter(null);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.5f*density);paint.setColor(HIDE);
            canvas.drawRoundRect(area,radius,radius,paint);
            area.inset(border*.75f,border*.75f);
            paint.setColor(STITCH);paint.setStrokeWidth(1.2f*density);
            paint.setPathEffect(new DashPathEffect(new float[]{5*density,4*density},0));
            canvas.drawRoundRect(area,radius-border,radius-border,paint);
        }
        @Override public boolean getPadding(Rect padding){
            int room=Math.round(border+density);
            padding.set(room,room,room,room);
            return true;
        }
        @Override public void setAlpha(int alpha){paint.setAlpha(alpha);}
        @Override public void setColorFilter(ColorFilter filter){}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
}

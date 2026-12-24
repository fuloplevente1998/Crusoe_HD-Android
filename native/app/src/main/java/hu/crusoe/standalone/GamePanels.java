package hu.crusoe.standalone;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** The game's panels share the activity's view tree and sit over the current scene. */
final class GamePanels extends FrameLayout {
    static final int GOLD = 0xffedc37e;
    static final int IVORY = 0xfff5e9cf;
    static final Typeface BODY = Typeface.create("serif", Typeface.NORMAL);
    static final Typeface HEADING = Typeface.create("serif", Typeface.BOLD);
    private static final int INK = 0xff102e2e;
    private static final int EDGE = 0xffa98453;
    private static final int DISABLED = 0xff304743;

    private final GameActivity activity;
    private final GameView scene;
    private final FrameLayout layers;
    private final TextView notice;
    private final Runnable clearNotice;

    GamePanels(GameActivity activity, GameView scene) {
        super(activity);
        this.activity = activity;
        this.scene = scene;
        addView(scene, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        layers = new FrameLayout(activity);
        addView(layers, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        notice = new TextView(activity);
        notice.setVisibility(GONE);
        notice.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        notice.setTextColor(IVORY);
        notice.setTextSize(15);
        notice.setTypeface(BODY);
        notice.setPadding(dp(14), dp(10), dp(14), dp(10));
        notice.setBackground(surface(INK, 12, EDGE));
        LayoutParams position = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT,
            Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        position.setMargins(dp(20), dp(noticeTopMarginDp(false)), dp(20), 0);
        layers.addView(notice, position);
        clearNotice = () -> notice.setVisibility(GONE);
        setOnApplyWindowInsetsListener((view, insets) -> {
            layers.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
    }

    Panel show(String title, LinearLayout content, boolean bottom, Runnable onCancel) {
        return show(title, content, null, bottom, onCancel);
    }

    Panel show(String title, LinearLayout content, LinearLayout actions, boolean bottom, Runnable onCancel) {
        return add(new Panel(title, content, actions, bottom, onCancel));
    }

    /** A page that covers the whole screen, the display cutout included. */
    Panel showPage(String title, View page) {
        layers.setClipToPadding(false);
        return add(new Panel(title, page));
    }

    private Panel add(Panel panel) {
        Panel previous = top();
        if (previous != null) previous.setVisibility(GONE);
        layers.addView(panel, layers.getChildCount() - 1,
            new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        scene.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        activity.panelVisibilityChanged(true);
        return panel;
    }

    Panel top() {
        int count = layers.getChildCount();
        return count > 1 ? (Panel) layers.getChildAt(count - 2) : null;
    }

    void dismissAll() {
        if (top() == null) return;
        layers.removeViews(0, layers.getChildCount() - 1);
        scene.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        activity.panelVisibilityChanged(false);
    }

    /** Below the status HUD (and its notice bar) in both orientations. */
    static int noticeTopMarginDp(boolean landscape) {
        return landscape ? 92 : 112;
    }

    TextView noticeView() {
        return notice;
    }

    void showNotice(String text) {
        removeCallbacks(clearNotice);
        // The HUD already shows the engine notice in the world; the pill is
        // only for panels and messages the HUD does not carry.
        if (top() == null && scene.screen == GameView.WORLD
                && text != null && text.equals(activity.engine.notice)) {
            notice.setVisibility(GONE);
            return;
        }
        LayoutParams position = (LayoutParams) notice.getLayoutParams();
        position.topMargin = dp(noticeTopMarginDp(getWidth() > getHeight()));
        notice.setLayoutParams(position);
        notice.setText(Texts.t(text));
        notice.setVisibility(VISIBLE);
        postDelayed(clearNotice, 3500);
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(clearNotice);
        super.onDetachedFromWindow();
    }

    Button button(String text, boolean primary) {
        Button button = new Button(activity);
        button.setText(Texts.t(text));
        button.setAllCaps(false);
        button.setTypeface(HEADING);
        button.setTextSize(15);
        button.setMinHeight(dp(48));
        button.setPadding(dp(12), dp(6), dp(12), dp(6));
        button.setTextColor(new ColorStateList(
            new int[][]{{-android.R.attr.state_enabled}, {android.R.attr.state_selected}, {}},
            new int[]{0xffa6b6ad, INK, primary ? INK : IVORY}));
        android.graphics.drawable.StateListDrawable background = new android.graphics.drawable.StateListDrawable();
        background.addState(new int[]{-android.R.attr.state_enabled}, surface(DISABLED, 14, 0xff59716a));
        if (!primary) background.addState(new int[]{android.R.attr.state_selected}, surface(GOLD, 14, GOLD));
        background.addState(new int[]{}, surface(primary ? GOLD : 0xff193b38, 14, GOLD));
        button.setBackgroundTintList(null);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x447f6e4a), background, null));
        return button;
    }

    GradientDrawable surface(int fill, int radius, int stroke) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(fill);
        background.setCornerRadius(dp(radius));
        if (stroke != Color.TRANSPARENT) background.setStroke(dp(1), stroke);
        return background;
    }

    GradientDrawable shaded(int top, int base, int radius, int stroke) {
        GradientDrawable background = surface(top, radius, stroke);
        background.setColors(new int[]{top, base});
        return background;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static final String[] TABS = {"Tarisznya", "Készítés", "Térkép", "Napló"};
    private FrameLayout mapDock;

    private LinearLayout navigation(int active) {
        LinearLayout row = new LinearLayout(activity);
        row.setTag("panel-navigation");
        row.setPadding(dp(6),dp(3),dp(6),dp(4));
        row.setBackground(shaded(0xff143d38,0xff092725,16,0xff836239));
        for (int i=0; i<TABS.length; i++) {
            int tab=i;
            TextView control = new TextView(activity) {
                @Override protected void onDraw(android.graphics.Canvas canvas) {
                    super.onDraw(canvas);
                    canvas.save();
                    canvas.translate((getWidth()-dp(25))/2f,dp(2));
                    scene.drawPanelIcon(canvas,tab,dp(25));
                    canvas.restore();
                }
            };
            control.setTag("panel-tab:"+i);
            control.setText(Texts.t(TABS[i]));
            control.setGravity(Gravity.CENTER_HORIZONTAL|Gravity.BOTTOM);
            control.setTypeface(HEADING);
            control.setTextSize(12);
            control.setMaxLines(1);
            control.setPadding(dp(1),dp(28),dp(1),dp(3));
            control.setMinHeight(dp(48));
            if(android.os.Build.VERSION.SDK_INT>=26)
                control.setAutoSizeTextTypeUniformWithConfiguration(9,12,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            control.setSelected(i==active);
            control.setTextColor(i==active ? GOLD : IVORY);
            control.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44edc37e),
                surface(i==active ? 0xff345344 : Color.TRANSPARENT,11,i==active ? EDGE : Color.TRANSPARENT),null));
            control.setOnClickListener(v -> {
                if (tab==active) return;
                activity.feedback();
                if (scene.screen==GameView.MAP) scene.closeMap();
                dismissAll();
                switch(tab) {
                    case 0 -> activity.inventory();
                    case 1 -> activity.crafting();
                    case 2 -> scene.openMap(-1);
                    case 3 -> activity.journal();
                }
            });
            row.addView(control,new LinearLayout.LayoutParams(0,LayoutParams.MATCH_PARENT,1));
        }
        return row;
    }

    void mapNavigation(boolean open) {
        if (mapDock!=null) {
            removeView(mapDock);
            mapDock=null;
        }
        if (open) {
            // Match the bottom-sheet card the other tabs sit in (#145): same
            // side/bottom inset, shaded surface, gold edge and rope border,
            // instead of a full-width strip flush with the screen bottom.
            mapDock=new FrameLayout(activity) {
                final PanelRope rope = new PanelRope(getResources().getDisplayMetrics().density);
                @Override protected void dispatchDraw(android.graphics.Canvas canvas) {
                    super.dispatchDraw(canvas);
                    rope.draw(canvas,dp(2),dp(2),getWidth()-dp(2),getHeight()-dp(2),dp(19));
                }
                @Override protected void onMeasure(int widthSpec, int heightSpec) {
                    int width = Math.min(MeasureSpec.getSize(widthSpec), dp(520));
                    super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), heightSpec);
                }
            };
            mapDock.setTag("map-navigation-dock");
            mapDock.setPadding(dp(3),dp(3),dp(3),dp(3));
            mapDock.setBackground(shaded(0xff184440,0xff092426,21,GOLD));
            mapDock.addView(navigation(2),new LayoutParams(LayoutParams.MATCH_PARENT,dp(56)));
            // A 2.5D WebView may already sit underneath the scene.
            LayoutParams position=new LayoutParams(LayoutParams.MATCH_PARENT,LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
            position.setMargins(dp(12),0,dp(12),dp(10));
            addView(mapDock,indexOfChild(layers),position);
        }
        requestLayout();
    }

    @Override protected void onMeasure(int w,int h) {
        if (mapDock!=null) {
            LayoutParams dockParams=(LayoutParams)mapDock.getLayoutParams();
            dockParams.leftMargin=layers.getPaddingLeft()+dp(12);
            dockParams.rightMargin=layers.getPaddingRight()+dp(12);
            dockParams.bottomMargin=layers.getPaddingBottom()+dp(10);
        }
        for (int i=0; i<layers.getChildCount(); i++)
            if (layers.getChildAt(i) instanceof Panel panel && panel.page!=null) panel.cover();
        super.onMeasure(w,h);
    }

    int mapInset(){
        return mapDock==null || !mapDock.isLaidOut() ? 0 : getHeight()-mapDock.getTop()-layers.getPaddingBottom();
    }

    final class Panel extends FrameLayout {
        final String title;
        final LinearLayout card;
        private final Runnable onCancel;
        Runnable onReveal;
        private final View page;

        Panel(String title, View page) {
            super(activity);
            this.title = title;
            this.page = page;
            onCancel = () -> {};
            card = null;
            setClickable(true);
            addView(page, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        }

        /** Reaches under the cutout with its background, not with its controls. */
        void cover() {
            int left = layers.getPaddingLeft(), top = layers.getPaddingTop();
            int right = layers.getPaddingRight(), bottom = layers.getPaddingBottom();
            LayoutParams position = (LayoutParams) getLayoutParams();
            position.setMargins(-left, -top, -right, -bottom);
            page.setPadding(left, top, right, bottom);
        }

        Panel(String title, LinearLayout content, LinearLayout actions, boolean bottom, Runnable onCancel) {
            super(activity);
            this.title = title;
            this.onCancel = onCancel;
            page = null;
            setClickable(true);
            if (onCancel != null) setOnClickListener(v -> cancel());
            setBackgroundColor(bottom ? 0x30091311 : 0x55091311);
            int tab = bottom && actions==null ? java.util.Arrays.asList(TABS).indexOf(title) : -1;
            boolean menu = bottom || title.equals("Pihenő");
            card = new LinearLayout(activity) {
                final PanelRope rope = menu ? new PanelRope(getResources().getDisplayMetrics().density) : null;
                @Override protected void dispatchDraw(android.graphics.Canvas canvas) {
                    super.dispatchDraw(canvas);
                    if (rope!=null) rope.draw(canvas,dp(2),dp(2),getWidth()-dp(2),getHeight()-dp(2),dp(19));
                }
                @Override protected void onMeasure(int widthSpec, int heightSpec) {
                    boolean wide = MeasureSpec.getSize(widthSpec) > MeasureSpec.getSize(heightSpec);
                    int width = Math.min(MeasureSpec.getSize(widthSpec), dp(520));
                    float heightLimit = wide ? .96f : bottom ? (actions == null ? .54f : .88f) : .68f;
                    int height = Math.round(MeasureSpec.getSize(heightSpec) * heightLimit);
                    super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(height, MeasureSpec.AT_MOST));
                }
            };
            card.setOrientation(LinearLayout.VERTICAL);
            card.setClickable(true);
            // Keep the divider within the existing bottom sheet inset.
            card.setPadding(dp(3), dp(3) - (bottom ? dp(1) : 0), dp(3), dp(3));
            card.setBackground(menu ? shaded(0xff184440, 0xff092426, 21, GOLD) : surface(INK, 21, EDGE));
            LinearLayout header = new LinearLayout(activity);
            header.setGravity(Gravity.CENTER_VERTICAL);
            header.setPadding(dp(16), 0, dp(5), 0);
            if (menu) {
                View compass = new View(activity) {
                    @Override protected void onDraw(android.graphics.Canvas canvas) {
                        activity.gameView.drawMenuCompass(canvas, getWidth());
                    }
                };
                header.addView(compass, new LinearLayout.LayoutParams(dp(32), dp(32)));
            }
            TextView heading = new TextView(activity);
            if (menu) heading.setPaddingRelative(dp(10), 0, 0, 0);
            heading.setText(Texts.t(title));
            heading.setTextColor(menu ? GOLD : IVORY);
            heading.setTextSize(23);
            heading.setTypeface(HEADING);
            if (android.os.Build.VERSION.SDK_INT >= 28) heading.setAccessibilityHeading(true);
            header.addView(heading, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
            if (onCancel != null) {
                Button close = button("×", false);
                close.setTextSize(23);
                if (menu) close.setTextColor(GOLD);
                close.setContentDescription(Texts.t("Bezárás"));
                close.setBackground(surface(Color.TRANSPARENT, 12, Color.TRANSPARENT));
                close.setOnClickListener(v -> cancel());
                header.addView(close, new LinearLayout.LayoutParams(dp(48), dp(48)));
            }
            if (!title.isEmpty()) card.addView(header, new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            if (menu) {
                View rule = new View(activity);
                rule.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{0x00edc37e, GOLD, 0x00edc37e}));
                card.addView(rule, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(1)));
            }
            ScrollView scroll = new ScrollView(activity);
            scroll.setTag("panel-scroll");
            scroll.addView(content);
            card.addView(scroll, new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, 1));
            if (tab>=0) card.addView(navigation(tab),new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT,dp(56)));
            if (actions != null) card.addView(actions, new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            LayoutParams position = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL | (bottom ? Gravity.BOTTOM : Gravity.CENTER_VERTICAL));
            position.setMargins(dp(12), dp(8), dp(12), dp(10));
            addView(card, position);
        }

        boolean isShowing() {
            return getParent() != null;
        }

        void cancel() {
            if (onCancel == null) return;
            dismiss();
            onCancel.run();
        }

        void dismiss() {
            if (!isShowing()) return;
            layers.removeView(this);
            Panel previous = top();
            if (previous != null) {
                if (previous.onReveal != null) previous.onReveal.run();
                previous.setVisibility(VISIBLE);
            }
            else scene.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_AUTO);
            activity.panelVisibilityChanged(previous != null);
        }
    }
}

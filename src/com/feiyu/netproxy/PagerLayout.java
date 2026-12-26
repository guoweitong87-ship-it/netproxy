package com.feiyu.netproxy;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.Scroller;

/** 轻量横向 ViewPager：跟手拖动、松手吸附、惯性滚动，不依赖 androidx。 */
public class PagerLayout extends ViewGroup {
    public interface OnPageChangedListener { void onPageSelected(int index); }

    private final Scroller scroller;
    private int touchSlop;
    private VelocityTracker tracker;
    private float downX, downY, lastX;
    private boolean dragging;
    private int currentPage = 0;
    private int pageWidth = 0;
    private boolean downInHScroll = false;
    private final java.util.List<OnPageChangedListener> listeners = new java.util.ArrayList<OnPageChangedListener>();

    public PagerLayout(Context c) { this(c, null); }

    public PagerLayout(Context c, AttributeSet attrs) {
        super(c, attrs);
        scroller = new Scroller(c, new android.view.animation.DecelerateInterpolator());
        touchSlop = ViewConfiguration.get(c).getScaledTouchSlop();
        setWillNotDraw(false);
    }

    public void setOnPageChangedListener(OnPageChangedListener l) { if (l != null) listeners.add(l); }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        int height = MeasureSpec.getSize(heightSpec);
        pageWidth = width;
        setMeasuredDimension(width, height);
        int childW = Math.min(width, (int) (600 * getResources().getDisplayMetrics().density));
        int wSpec = MeasureSpec.makeMeasureSpec(childW, MeasureSpec.EXACTLY);
        int hSpec = MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY);
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).measure(wSpec, hSpec);
        }
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int w = r - l;
        pageWidth = w;
        int childW = Math.min(w, (int) (600 * getResources().getDisplayMetrics().density));
        int leftPad = (w - childW) / 2;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            child.layout(i * w + leftPad, 0, i * w + leftPad + childW, b - t);
        }
        if (!scroller.isFinished()) return;
        scrollTo(currentPage * w, 0);
    }

    public int getCurrentPage() { return currentPage; }

    public void setCurrentPage(int index, boolean smooth) {
        int n = getChildCount();
        if (n == 0) return;
        index = Math.max(0, Math.min(n - 1, index));
        int dest = index * getWidth();
        boolean changed = index != currentPage;
        currentPage = index;
        if (smooth) {
            scroller.startScroll(getScrollX(), 0, dest - getScrollX(), 0, 260);
            invalidate();
        } else {
            scrollTo(dest, 0);
        }
        if (changed) notifyPage(index);
    }

    @Override public void computeScroll() {
        if (scroller.computeScrollOffset()) {
            scrollTo(scroller.getCurrX(), 0);
            postInvalidateOnAnimation();
        }
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent ev) {
        int action = ev.getActionMasked();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                downX = ev.getX(); downY = ev.getY(); lastX = downX;
                dragging = false;
                downInHScroll = touchedInHScroll(ev.getX(), ev.getY());
                if (tracker != null) tracker.recycle();
                tracker = VelocityTracker.obtain();
                tracker.addMovement(ev);
                if (!scroller.isFinished()) { scroller.abortAnimation(); dragging = true; return true; }
                return false;
            case MotionEvent.ACTION_MOVE:
                if (tracker != null) tracker.addMovement(ev);
                if (downInHScroll) return false;
                float dx = ev.getX() - downX;
                float dy = ev.getY() - downY;
                if (!dragging && Math.abs(dx) > touchSlop && Math.abs(dx) > Math.abs(dy) * 1.2f) {
                    dragging = true;
                    lastX = ev.getX();
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                }
                return false;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                return false;
            default:
                return false;
        }
    }

    @Override public boolean onTouchEvent(MotionEvent ev) {
        if (tracker == null) tracker = VelocityTracker.obtain();
        tracker.addMovement(ev);
        int action = ev.getActionMasked();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                downX = ev.getX(); downY = ev.getY(); lastX = downX;
                if (!scroller.isFinished()) { scroller.abortAnimation(); }
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!dragging) {
                    float dx0 = ev.getX() - downX;
                    if (Math.abs(dx0) > touchSlop) dragging = true;
                }
                if (dragging) {
                    float dx = lastX - ev.getX();
                    lastX = ev.getX();
                    int maxScroll = (getChildCount() - 1) * getWidth();
                    int target = (int) (getScrollX() + dx);
                    if (target < 0) target = (int) (target * 0.3f);
                    if (target > maxScroll) target = maxScroll + (int) ((target - maxScroll) * 0.3f);
                    scrollTo(target, 0);
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                if (dragging) {
                    int width = Math.max(1, getWidth());
                    int page = Math.round(getScrollX() / (float) width);
                    if (tracker != null) {
                        tracker.computeCurrentVelocity(1000);
                        float vx = tracker.getXVelocity();
                        if (Math.abs(vx) > 900) {
                            page = vx < 0 ? page + 1 : page - 1;
                        }
                    }
                    page = Math.max(0, Math.min(getChildCount() - 1, page));
                    boolean changed = page != currentPage;
                    currentPage = page;
                    scroller.startScroll(getScrollX(), 0, page * width - getScrollX(), 0, 240);
                    invalidate();
                    if (changed) notifyPage(page);
                }
                dragging = false;
                if (tracker != null) { tracker.recycle(); tracker = null; }
                return true;
            }
        }
        return true;
    }

    /** 触摸点是否落在可横向滚动控件（如快捷指令 HorizontalScrollView）内，是则让给它处理。 */
    private boolean touchedInHScroll(float x, float y) {
        int w = Math.max(1, getWidth());
        int page = (int) ((x + getScrollX()) / w);
        if (page < 0 || page >= getChildCount()) page = Math.max(0, Math.min(getChildCount() - 1, page));
        View pageView = getChildAt(page);
        if (pageView == null) return false;
        float localX = x + getScrollX() - page * w;
        return hasHScroll(pageView, localX, y);
    }

    private boolean hasHScroll(View v, float x, float y) {
        if (x < 0 || y < 0 || x > v.getWidth() || y > v.getHeight()) return false;
        if (v instanceof android.widget.HorizontalScrollView) return true;
        if (!(v instanceof ViewGroup)) return false;
        ViewGroup g = (ViewGroup) v;
        for (int i = g.getChildCount() - 1; i >= 0; i--) {
            View c = g.getChildAt(i);
            if (c.getVisibility() != View.VISIBLE) continue;
            if (hasHScroll(c, x - c.getLeft() + g.getScrollX(), y - c.getTop() + g.getScrollY())) return true;
        }
        return false;
    }

    private void notifyPage(int index) {
        for (OnPageChangedListener l : listeners) {
            if (l != null) l.onPageSelected(index);
        }
    }
}

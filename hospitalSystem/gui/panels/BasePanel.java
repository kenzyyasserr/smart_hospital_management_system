package gui.panels;

import event.AppListener;
import event.EventPublisher;
import event.EventType;
import facade.HospitalFacade;
import gui.Theme;
import gui.UiUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.EnumSet;
import java.util.Set;

// TEMPLATE METHOD: build() fixes the order of the steps every screen goes through;
// each screen only fills in the four steps. The base class also connects every screen to the
// Observer (EventPublisher) so it reloads itself when the data it shows changes.
public abstract class BasePanel extends JPanel {
    protected final HospitalFacade facade;

    private final AppListener listener = this::onEvent;
    private Timer autoRefresh;
    private boolean refreshQueued;

    protected BasePanel(HospitalFacade facade) {
        this.facade = facade;
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(18, 22, 18, 22));
    }

    // ----- the template method: the skeleton is fixed, the steps are not -----
    // It is called by the creator AFTER the constructor, so the subclass fields already exist.
    public final BasePanel build() {
        initComponents();
        setupLayout();
        registerListeners();
        refresh();
        return this;
    }

    protected abstract void initComponents();     // 1. create the components
    protected abstract void setupLayout();        // 2. place them
    protected abstract void registerListeners();  // 3. connect buttons and fields
    protected abstract void loadData();           // 4. fill them from the facade (also used to refresh)

    // ----- hooks with a default (a screen overrides them only when needed) -----
    protected Set<EventType> refreshOn()      { return EnumSet.noneOf(EventType.class); }
    protected int autoRefreshSeconds()        { return 0; }

    // ----- Observer: subscribe while the screen is on screen, unsubscribe when it goes away -----
    @Override public void addNotify() {
        super.addNotify();
        EventPublisher.getInstance().subscribe(listener);
        int seconds = autoRefreshSeconds();
        if (seconds > 0 && autoRefresh == null) {
            autoRefresh = new Timer(seconds * 1000, e -> refresh());
            autoRefresh.start();
        }
    }

    @Override public void removeNotify() {
        EventPublisher.getInstance().unsubscribe(listener);
        if (autoRefresh != null) { autoRefresh.stop(); autoRefresh = null; }
        super.removeNotify();
    }

    private void onEvent(EventType type) {
        if (!refreshOn().contains(type) || refreshQueued) return;
        // one change can publish several events: wait until they are all sent, then reload once,
        // and always on the Swing thread
        refreshQueued = true;
        SwingUtilities.invokeLater(() -> { refreshQueued = false; refresh(); });
    }

    protected final void refresh() {
        try {
            loadData();
        } catch (RuntimeException e) {
            UiUtils.toast(this, UiUtils.messageOf(e), Theme.RED);
        }
    }

    // ----- helpers for the screens -----
    // runs one operation; a business error becomes a clear message instead of a crash
    protected final boolean attempt(Runnable action, String successMessage) {
        try {
            action.run();
        } catch (RuntimeException e) {
            UiUtils.error(this, UiUtils.messageOf(e));
            return false;
        }
        if (successMessage != null) UiUtils.success(this, successMessage);
        return true;
    }

    // a card with a title on the left and some buttons on the right (the top bar of most screens)
    protected static JPanel topBar(String title, JComponent... right) {
        UiUtils.Card bar = new UiUtils.Card(new BorderLayout(12, 0));
        bar.add(UiUtils.heading(title), BorderLayout.WEST);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        for (JComponent c : right) buttons.add(c);
        bar.add(buttons, BorderLayout.EAST);
        return bar;
    }

    // a table inside a white card
    protected static JPanel tableCard(JComponent table) {
        UiUtils.Card card = new UiUtils.Card(new BorderLayout());
        card.add(UiUtils.scroll(table), BorderLayout.CENTER);
        return card;
    }
}
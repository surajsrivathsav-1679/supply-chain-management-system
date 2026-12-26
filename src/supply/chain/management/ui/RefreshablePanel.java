package supply.chain.management.ui;

/**
 * Contract for dashboard/module panels that refresh live MySQL data.
 */
public interface RefreshablePanel {
    void refreshData();
}

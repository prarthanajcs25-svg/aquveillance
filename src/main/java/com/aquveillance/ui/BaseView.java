package com.aquveillance.ui;

import com.aquveillance.model.Permission;
import com.aquveillance.model.User;
import com.aquveillance.service.AppContext;
import javafx.scene.Node;

/** Every screen extends this class: it declares who may open it and builds its layout from fresh data. */
public abstract class BaseView {
    protected final AppContext ctx;

    protected BaseView(AppContext ctx) { this.ctx = ctx; }

    public abstract String getTitle();

    public String getSubtitle() { return ""; }

    /** Sidebar group this screen belongs to. */
    public String getSection() { return "OVERVIEW"; }

    /** Permission needed to open the screen (null = every signed-in user). */
    public abstract Permission getPermission();

    public boolean isVisibleFor(User user) {
        return getPermission() == null || user.can(getPermission());
    }

    public abstract Node build() throws Exception;
}

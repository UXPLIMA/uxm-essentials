package com.uxplima.uxmessentials.shared.application.permission;

public interface PermissionHolder {

    boolean isPermissionSet(String node);

    boolean hasPermission(String node);

    boolean isOp();
}

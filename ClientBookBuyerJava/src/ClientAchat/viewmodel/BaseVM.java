package ClientAchat.viewmodel;

import ClientAchat.controller.ControllerBase;

import java.awt.event.ActionListener;

public interface BaseVM {
    void setControllerBase(ActionListener controllerBase);

    void clearAll();
}

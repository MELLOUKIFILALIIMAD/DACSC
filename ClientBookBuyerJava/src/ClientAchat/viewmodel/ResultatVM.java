package ClientAchat.viewmodel;

import ClientAchat.controller.ControllerBase;
import ClientAchat.controller.ControllerResultat;

import java.awt.event.ActionListener;

public interface ResultatVM {

    void setControllerResultat(ActionListener c);
    void setControllerBase(ControllerBase controller);
}

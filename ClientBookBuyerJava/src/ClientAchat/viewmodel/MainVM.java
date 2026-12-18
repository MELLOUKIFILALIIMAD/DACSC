package ClientAchat.viewmodel;


import ClientAchat.controller.ControllerBase;

public interface MainVM {
    String[] promptForConnect();

    void setControllerBase(ControllerBase c);
    void run();
}
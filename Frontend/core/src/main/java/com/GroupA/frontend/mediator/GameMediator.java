package com.GroupA.frontend.mediator;

/**
 * Design Pattern: Mediator (Mediator Interface)
 * Defines the communication contract used by colleague components (InputHandler, MahjongBoard).
 */
public interface GameMediator {
    void notify(Object sender, String event);
}

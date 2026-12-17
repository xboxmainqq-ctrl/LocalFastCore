package ru.nexora.world;

/** Read-only coordinates shared by world systems that consume player positions. */
public interface PlayerPositionView {
    double x();
    double y();
    double z();
}

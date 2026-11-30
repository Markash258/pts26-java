package sk.uniba.fmph.dcs.power_grid;

import java.util.Objects;

public final class SerializedGameState {
    private final String state;

    public SerializedGameState(final String state) {
        this.state = Objects.requireNonNull(state, "state must not be null");
    }

    public String getState() {
        return state;
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof SerializedGameState)) {
            return false;
        }
        SerializedGameState other = (SerializedGameState) obj;
        return state.equals(other.state);
    }

    @Override
    public int hashCode() {
        return state.hashCode();
    }

    @Override
    public String toString() {
        return "SerializedGameState[state=" + state + "]";
    }
}

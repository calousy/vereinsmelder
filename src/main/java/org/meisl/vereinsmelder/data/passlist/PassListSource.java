package org.meisl.vereinsmelder.data.passlist;

import java.util.List;

public interface PassListSource {

    boolean isConfigured();

    /** The complete list, or a PassListException. Never a part of it. */
    List<PassListEntry> load();
}

package com.nebulosa.carlauncher;

import java.util.Iterator;

/* JADX INFO: loaded from: classes.dex */
public final class ObdActivity$$ExternalSyntheticBackport0 {
    public static String m(CharSequence charSequence, Iterable iterable) {
        if (charSequence == null) {
            throw new NullPointerException("delimiter");
        }
        StringBuilder sb = new StringBuilder();
        Iterator it = iterable.iterator();
        if (it.hasNext()) {
            while (true) {
                sb.append((CharSequence) it.next());
                if (!it.hasNext()) {
                    break;
                }
                sb.append(charSequence);
            }
        }
        return sb.toString();
    }
}

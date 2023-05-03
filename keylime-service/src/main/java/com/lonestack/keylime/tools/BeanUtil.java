package com.lonestack.keylime.tools;

import org.springframework.beans.BeanUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class BeanUtil {

    public static <T, R> T copy(R source, Supplier<T> supplier) {
        if (source == null) {
            return null;
        }
        T target = supplier.get();
        BeanUtils.copyProperties(source, target);
        return target;
    }

    public static <T, R> List<T> copyList(List<R> sourceList, Supplier<T> supplier) {
        if (sourceList == null) {
            return null;
        }
        List<T> list = new ArrayList<>();
        sourceList.forEach(source -> list.add(copy(source, supplier)));
        return list;
    }
}

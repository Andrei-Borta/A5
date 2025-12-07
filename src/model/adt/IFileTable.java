package model.adt;

import exceptions.LanguageInterpreterADTException;
import model.value.StringValue;
import java.io.BufferedReader;

public interface IFileTable<K, V> extends IDictionary<K, V> {
    void remove(K key) throws LanguageInterpreterADTException;
}

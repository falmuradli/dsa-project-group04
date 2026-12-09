package model;

import java.util.ArrayList;
import java.util.List;

public class AuditLog {
    public static class Entry {
        private final int eventNumber;

        private final String description;

        private Entry prev;

        private Entry next;

        private Entry (int eventNumber, String description) {
            this.eventNumber = eventNumber;
            this.description = description;
        }

        public int getEventNumber(){
            return eventNumber;
        }

        public String getDescription(){
            return description;
        }

        @Override 
        public String toString(){
            return "#"+eventNumber+" "+description;
        }
    }

    private Entry head;
    private Entry tail;
    private int size;

    public int append(String description) {
        Entry entry = new Entry(++size, description);
        if(tail == null) {
            head = tail = entry;
        } else {
            tail.next = entry;
            entry.prev = tail;
            tail = entry;
        }
        return entry.eventNumber;
    }

    public int size(){
        return size;
    }

    public boolean isEmpty(){
        return size==0;
    }

    public List<Entry> toList(){
        List<Entry> res = new ArrayList<>();
        for(Entry curr = head; curr != null; curr = curr.next){
            res.add(curr);
        }
        return res;
    }

    public List<Entry> toListReversed(){
        List<Entry> res = new ArrayList<>();
        for(Entry curr = tail; curr != null; curr = curr.prev){
            res.add(curr);
        }
        return res;
    }
}

package de.jotb.databaseplayground.jpa.lombok;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.HashSet;
import java.util.Objects;

import static java.lang.System.out;

public class LombokExampleMainRunner {

    @EqualsAndHashCode(onlyExplicitlyIncluded = true)
    @AllArgsConstructor
    public static class ProblemClazz {
        @EqualsAndHashCode.Include
        private Long id;

        private String name;
    }

    @AllArgsConstructor
    @Getter
    public static class GoodClazz {

        private Long id;
        private String name;

        @Override
        public boolean equals(Object obj) {
            if (this == obj)
                return true;
            if (obj == null)
                return false;
            if (getClass() != obj.getClass())
                return false;
            GoodClazz other = (GoodClazz) obj;
            return id != null && id.equals(other.getId());
        }

        @Override
        public int hashCode() {
            return Objects.hashCode(id);
        }
    }

    public static void main(String[] args) {
        var one = new ProblemClazz(null, "One");
        var two = new ProblemClazz(null, "Two");


        var mySet = new HashSet<ProblemClazz>();
        mySet.add(one);
        mySet.add(two);
        out.println(mySet.size());

        var three = new GoodClazz(null, "Three");
        var four = new GoodClazz(null, "Four");

        var mySet2 = new HashSet<GoodClazz>();
        mySet2.add(three);
        mySet2.add(four);
        out.println(mySet2.size());
    }
}

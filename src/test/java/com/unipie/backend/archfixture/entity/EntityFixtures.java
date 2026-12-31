package com.unipie.backend.archfixture.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

public final class EntityFixtures {
    @Entity
    @Table(name = "valid_entities")
    public static class ValidEntity {
        public enum Status {
            OPEN
        }

        @Id
        private Long id;

        private String title;

        protected ValidEntity() {}

        public Long getId() {
            return id;
        }

        public String getTitle() {
            return title;
        }

        public void changeTitle(String nextTitle) {
            title = nextTitle;
        }
    }

    @Entity
    @Table(name = "setter_entities")
    public static class SetterEntity {
        @Id
        private Long id;

        private String title;

        protected SetterEntity() {}

        public Long getId() {
            return id;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String nextTitle) {
            title = nextTitle;
        }
    }

    @Entity
    @Table(name = "public_ctor_entities")
    public static class PublicNoArgsEntity {
        @Id
        private Long id;

        public PublicNoArgsEntity() {}

        public Long getId() {
            return id;
        }
    }

    @Entity
    @Table(name = "missing_no_args_entities")
    public static class MissingNoArgsEntity {
        @Id
        private Long id;

        public MissingNoArgsEntity(Long id) {
            this.id = id;
        }

        public Long getId() {
            return id;
        }
    }

    @Entity
    public static class MissingTableEntity {
        @Id
        private Long id;

        protected MissingTableEntity() {}

        public Long getId() {
            return id;
        }
    }

    @Entity
    @Table
    public static class EmptyTableNameEntity {
        @Id
        private Long id;

        protected EmptyTableNameEntity() {}

        public Long getId() {
            return id;
        }
    }

    @Entity
    @Table(name = "CamelCaseTable")
    public static class CamelCaseTableEntity {
        @Id
        private Long id;

        protected CamelCaseTableEntity() {}

        public Long getId() {
            return id;
        }
    }

    @Entity
    @Table(name = "kebab-case-table")
    public static class KebabCaseTableEntity {
        @Id
        private Long id;

        protected KebabCaseTableEntity() {}

        public Long getId() {
            return id;
        }
    }

    @Entity
    @Table(name = "members_")
    public static class TrailingUnderscoreTableEntity {
        @Id
        private Long id;

        protected TrailingUnderscoreTableEntity() {}

        public Long getId() {
            return id;
        }
    }

    @Entity
    @Table(name = "team__rooms")
    public static class DoubleUnderscoreTableEntity {
        @Id
        private Long id;

        protected DoubleUnderscoreTableEntity() {}

        public Long getId() {
            return id;
        }
    }
}

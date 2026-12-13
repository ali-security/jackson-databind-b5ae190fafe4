package com.fasterxml.jackson.databind.views;

import com.fasterxml.jackson.annotation.*;
import com.fasterxml.jackson.databind.BaseMapTest;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonPOJOBuilder;

// [databind#5969] / [databind#5971]: `@JsonView` must be honored in the remaining
// property-based-creator buffering paths too: `@JsonUnwrapped` (bean and builder
// variants), for both view-restricted creator parameters and view-restricted
// regular properties seen before the creator is complete.
public class CreatorViewBypassUnwrappedAndExtTypeIdTest extends BaseMapTest
{
    static class PublicV { }
    static class AdminV extends PublicV { }

    static class Extra {
        public String note;
    }

    // Bean + @JsonUnwrapped, view-restricted CREATOR parameter (#5971)
    static class UnwrappedCreatorBean {
        final String name;
        final String password;

        @JsonUnwrapped
        public Extra extra;

        @JsonCreator
        public UnwrappedCreatorBean(@JsonProperty("name") String n,
                @JsonProperty("password") @JsonView(AdminV.class) String p) {
            name = n;
            password = p;
        }
    }

    // Bean + @JsonUnwrapped, view-restricted regular (setter) property
    // seen before the creator is complete (#5969)
    static class UnwrappedSetterBean {
        final String name, city;
        String password;

        @JsonUnwrapped
        public Extra extra;

        @JsonCreator
        public UnwrappedSetterBean(@JsonProperty("name") String n,
                @JsonProperty("city") String c) {
            name = n;
            city = c;
        }

        @JsonView(AdminV.class)
        public void setPassword(String p) { password = p; }
    }

    // Builder + @JsonUnwrapped, view-restricted CREATOR parameter (#5971)
    @JsonDeserialize(builder = UnwrappedCreatorUser.Builder.class)
    static class UnwrappedCreatorUser {
        final String name, password;
        final Extra extra;

        UnwrappedCreatorUser(String n, String p, Extra e) {
            name = n;
            password = p;
            extra = e;
        }

        @JsonPOJOBuilder(withPrefix = "with")
        static class Builder {
            final String name, password;
            Extra extra;

            @JsonCreator
            public Builder(@JsonProperty("name") String n,
                    @JsonProperty("password") @JsonView(AdminV.class) String p) {
                name = n;
                password = p;
            }

            @JsonUnwrapped
            public Builder withExtra(Extra e) { extra = e; return this; }

            public UnwrappedCreatorUser build() {
                return new UnwrappedCreatorUser(name, password, extra);
            }
        }
    }

    // Builder + @JsonUnwrapped, view-restricted regular (with-method) property
    // seen before the creator is complete (#5969)
    @JsonDeserialize(builder = UnwrappedSetterUser.Builder.class)
    static class UnwrappedSetterUser {
        final String name, city, password;
        final Extra extra;

        UnwrappedSetterUser(String n, String c, String p, Extra e) {
            name = n;
            city = c;
            password = p;
            extra = e;
        }

        @JsonPOJOBuilder(withPrefix = "with")
        static class Builder {
            final String name, city;
            String password;
            Extra extra;

            @JsonCreator
            public Builder(@JsonProperty("name") String n,
                    @JsonProperty("city") String c) {
                name = n;
                city = c;
            }

            @JsonView(AdminV.class)
            public Builder withPassword(String p) { password = p; return this; }

            @JsonUnwrapped
            public Builder withExtra(Extra e) { extra = e; return this; }

            public UnwrappedSetterUser build() {
                return new UnwrappedSetterUser(name, city, password, extra);
            }
        }
    }

    private final ObjectMapper MAPPER = newJsonMapper();

    /*
    /**********************************************************************
    /* Bean, @JsonUnwrapped
    /**********************************************************************
     */

    public void testUnwrappedBeanViewHonoredForCreatorProp() throws Exception {
        String json = a2q("{'password':'BYPASS','note':'n','name':'alice'}");
        UnwrappedCreatorBean b = MAPPER.readerFor(UnwrappedCreatorBean.class)
                .withView(PublicV.class).readValue(json);
        assertEquals("alice", b.name);
        assertNotNull(b.extra);
        assertEquals("n", b.extra.note);
        assertNull("password should be hidden by active view", b.password);
    }

    public void testUnwrappedBeanAdminViewStillWritesCreatorProp() throws Exception {
        String json = a2q("{'password':'OK','note':'n','name':'alice'}");
        UnwrappedCreatorBean b = MAPPER.readerFor(UnwrappedCreatorBean.class)
                .withView(AdminV.class).readValue(json);
        assertEquals("password should be writable under AdminV", "OK", b.password);
        assertEquals("n", b.extra.note);
    }

    public void testUnwrappedBeanViewHonoredBetweenCreatorProps() throws Exception {
        String json = a2q("{'name':'alice','password':'BYPASS','note':'n','city':'NY'}");
        UnwrappedSetterBean b = MAPPER.readerFor(UnwrappedSetterBean.class)
                .withView(PublicV.class).readValue(json);
        assertEquals("alice", b.name);
        assertEquals("NY", b.city);
        assertNotNull(b.extra);
        assertEquals("n", b.extra.note);
        assertNull("password should be hidden by active view", b.password);
    }

    public void testUnwrappedBeanAdminViewStillWritesSetter() throws Exception {
        String json = a2q("{'name':'alice','password':'OK','note':'n','city':'NY'}");
        UnwrappedSetterBean b = MAPPER.readerFor(UnwrappedSetterBean.class)
                .withView(AdminV.class).readValue(json);
        assertEquals("password should be writable under AdminV", "OK", b.password);
    }

    /*
    /**********************************************************************
    /* Builder, @JsonUnwrapped
    /**********************************************************************
     */

    public void testUnwrappedBuilderViewHonoredForCreatorProp() throws Exception {
        String json = a2q("{'password':'BYPASS','note':'n','name':'alice'}");
        UnwrappedCreatorUser u = MAPPER.readerFor(UnwrappedCreatorUser.class)
                .withView(PublicV.class).readValue(json);
        assertEquals("alice", u.name);
        assertNotNull(u.extra);
        assertEquals("n", u.extra.note);
        assertNull("password should be hidden by active view", u.password);
    }

    public void testUnwrappedBuilderAdminViewStillWritesCreatorProp() throws Exception {
        String json = a2q("{'password':'OK','note':'n','name':'alice'}");
        UnwrappedCreatorUser u = MAPPER.readerFor(UnwrappedCreatorUser.class)
                .withView(AdminV.class).readValue(json);
        assertEquals("password should be writable under AdminV", "OK", u.password);
        assertEquals("n", u.extra.note);
    }

    public void testUnwrappedBuilderViewHonoredBetweenCreatorProps() throws Exception {
        String json = a2q("{'name':'alice','password':'BYPASS','note':'n','city':'NY'}");
        UnwrappedSetterUser u = MAPPER.readerFor(UnwrappedSetterUser.class)
                .withView(PublicV.class).readValue(json);
        assertEquals("alice", u.name);
        assertEquals("NY", u.city);
        assertNotNull(u.extra);
        assertEquals("n", u.extra.note);
        assertNull("password should be hidden by active view", u.password);
    }

    public void testUnwrappedBuilderAdminViewStillWritesProp() throws Exception {
        String json = a2q("{'name':'alice','password':'OK','note':'n','city':'NY'}");
        UnwrappedSetterUser u = MAPPER.readerFor(UnwrappedSetterUser.class)
                .withView(AdminV.class).readValue(json);
        assertEquals("password should be writable under AdminV", "OK", u.password);
    }
}

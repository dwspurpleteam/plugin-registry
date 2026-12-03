package ru.itmo.pluginservice.simplepluginregistry.controller;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class FrontendControllerTest {

    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new FrontendController()).build();

    @Test
    void forwardsCatalogAndNestedRoutesToFrontend() throws Exception {
        for (String path : new String[]{"/plugins", "/plugins/new", "/plugins/example/versions"}) {
            mockMvc.perform(get(path)).andExpect(status().isOk()).andExpect(forwardedUrl("/index.html"));
        }
    }
}

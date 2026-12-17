package com.thepantry.recipeservice.controllers;

import com.thepantry.recipeservice.application.units.GetUnitsHandler;
import com.thepantry.recipeservice.application.units.UnitDto;
import com.thepantry.recipeservice.infrastructure.security.SecurityConfig;
import org.springframework.context.annotation.Import;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UnitController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("test")
class UnitControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetUnitsHandler getUnitsHandler;

    @Test
    void getUnits_ShouldReturnUnitsInSnakeCase() throws Exception {
        when(getUnitsHandler.handle()).thenReturn(List.of(
                new UnitDto("fl oz", "fluid ounce", "VOLUME", "IMPERIAL", "ml", 29.5735295625),
                new UnitDto("piece", "piece", "COUNT", "UNIVERSAL", null, null)));

        mockMvc.perform(get("/units"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].short_name").value("fl oz"))
                .andExpect(jsonPath("$.data[0].long_name").value("fluid ounce"))
                .andExpect(jsonPath("$.data[0].type").value("VOLUME"))
                .andExpect(jsonPath("$.data[0].base_unit").value("ml"))
                .andExpect(jsonPath("$.data[0].to_base_factor").value(29.5735295625))
                .andExpect(jsonPath("$.data[1].to_base_factor").doesNotExist())
                .andExpect(jsonPath("$.data[1].system").value("UNIVERSAL"));
    }
}

package cl.bexai.productos;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.bexai.productos.model.Producto;
import cl.bexai.productos.repository.ProductoRepository;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:productos_test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.uploads.dir=target/test-uploads/productos"
})
class ProductosApplicationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ProductoRepository productoRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void contextLoadsYListaProductosSembrados() throws Exception {
        mockMvc.perform(get("/api/productos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(15)));
    }

    @Test
    void autorizacionStockDirectoSoloParaBodegaYAdmin() throws Exception {
        Producto producto = productoRepository.findAll().get(0);

        mockMvc.perform(patch("/api/productos/" + producto.getId() + "/stock")
                        .header("X-User-Role", "Operador")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stock\": 99}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/productos/" + producto.getId() + "/stock")
                        .header("X-User-Role", "Bodega")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stock\": 35}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock", is(35)));

        mockMvc.perform(patch("/api/productos/" + producto.getId() + "/stock")
                        .header("X-User-Role", "Admin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stock\": 42}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock", is(42)));
    }

    @Test
    void subirConsultarAsociarYEliminarFotografiaProducto() throws Exception {
        Producto producto = productoRepository.findAll().get(0);
        byte[] bytesJpeg = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xD9};
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo",
                "producto.jpg",
                MediaType.IMAGE_JPEG_VALUE,
                bytesJpeg
        );

        String respuestaUpload = mockMvc.perform(multipart("/api/productos/imagenes")
                        .file(archivo)
                        .header("X-User-Role", "Admin"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.imagenUrl", containsString("/api/productos/imagenes/prod_")))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Matcher matcher = Pattern.compile("\"imagenUrl\"\\s*:\\s*\"([^\"]+)\"").matcher(respuestaUpload);
        org.junit.jupiter.api.Assertions.assertTrue(matcher.find());
        String imagenUrl = matcher.group(1);

        // Descargar la fotografía persistida
        mockMvc.perform(get(imagenUrl))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(bytesJpeg));

        // Asociar la referencia de imagen al producto
        String payload = String.format(
                Locale.US,
                "{\"codigoBarras\":\"%s\",\"nombre\":\"%s\",\"categoria\":\"%s\",\"precio\":%.1f,\"stock\":%d,\"stockMinimo\":%d,\"sucursal\":\"%s\",\"imagenUrl\":\"%s\"}",
                producto.getCodigoBarras(),
                producto.getNombre(),
                producto.getCategoria(),
                producto.getPrecio(),
                producto.getStock(),
                producto.getStockMinimo(),
                producto.getSucursal(),
                imagenUrl
        );

        mockMvc.perform(put("/api/productos/" + producto.getId())
                        .header("X-User-Role", "Admin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imagenUrl", is(imagenUrl)));

        // Eliminar fotografía del producto
        mockMvc.perform(delete("/api/productos/" + producto.getId() + "/imagen")
                        .header("X-User-Role", "Admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imagenUrl", nullValue()));
    }
}

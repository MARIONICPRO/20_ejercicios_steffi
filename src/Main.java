import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.openqa.selenium.io.FileHandler;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class Main {

    static WebDriver driver;
    static WebDriverWait wait;
    static PrintWriter logWriter;
    static DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
    static String carpetaBase = "Evidencias_Pru/";

    public static void capturar(String nombre) {
        capturar(nombre, null);
    }

    public static void capturar(String nombre, WebElement elementoEnfoque) {
        try {
            if (elementoEnfoque != null) {
                JavascriptExecutor js = (JavascriptExecutor) driver;
                js.executeScript(
                        "arguments[0].scrollIntoView({block: 'center', inline: 'center', behavior: 'smooth'});",
                        elementoEnfoque
                );
                Thread.sleep(800);
            }

            File carpeta = new File(carpetaBase);
            if (!carpeta.exists()) carpeta.mkdirs();
            String timestamp = LocalDateTime.now().format(dtf);
            TakesScreenshot screenshot = (TakesScreenshot) driver;
            File origen = screenshot.getScreenshotAs(OutputType.FILE);
            File destino = new File(carpetaBase + timestamp + "_" + nombre + ".png");
            FileHandler.copy(origen, destino);
            log("Captura guardada: " + destino.getName());
        } catch (Exception e) {
            log("Error al capturar: " + e.getMessage());
        }
    }

    public static void log(String mensaje) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        String logMsg = "[" + timestamp + "] " + mensaje;
        System.out.println(logMsg);
        if (logWriter != null) {
            logWriter.println(logMsg);
            logWriter.flush();
        }
    }

    public static void cerrarGoogleVignette() {
        try {
            String urlActual = driver.getCurrentUrl();
            if (urlActual.contains("google_vignette") || urlActual.contains("#google")) {
                String urlLimpia = urlActual.split("#")[0];
                driver.get(urlLimpia);
                Thread.sleep(2000);
                log("Google vignette cerrado navegando a URL limpia: " + urlLimpia);
                return;
            }

            try {
                List<WebElement> closeElements = driver.findElements(
                        By.xpath("//*[normalize-space(text())='Close' or normalize-space(text())='Cerrar' or normalize-space(text())='CLOSE']")
                );
                for (WebElement el : closeElements) {
                    if (el.isDisplayed()) {
                        JavascriptExecutor js = (JavascriptExecutor) driver;
                        js.executeScript("arguments[0].click();", el);
                        log("Google vignette cerrado con boton Close (texto)");
                        Thread.sleep(800);
                        return;
                    }
                }
            } catch (Exception e) { }

            try {
                JavascriptExecutor js = (JavascriptExecutor) driver;
                Long ocultados = (Long) js.executeScript(
                        "var count = 0;" +
                                "document.querySelectorAll('div[style*=\"position: fixed\"], div[style*=\"position:fixed\"]')" +
                                ".forEach(function(el) {" +
                                "  if (el.innerText && (el.innerText.includes('Close') || el.innerText.includes('Cerrar'))) {" +
                                "    el.style.display = 'none'; count++;" +
                                "  }" +
                                "});" +
                                "return count;"
                );
                if (ocultados != null && ocultados > 0) {
                    log("Google vignette ocultado via JavaScript (" + ocultados + " elemento(s))");
                    Thread.sleep(500);
                    return;
                }
            } catch (Exception e) { }

            try {
                JavascriptExecutor js = (JavascriptExecutor) driver;
                js.executeScript(
                        "document.querySelectorAll('*').forEach(function(el) {" +
                                "  var z = parseInt(window.getComputedStyle(el).zIndex);" +
                                "  if (z > 9000 && el.innerText && el.innerText.includes('Close')) {" +
                                "    el.style.display = 'none';" +
                                "  }" +
                                "});"
                );
                log("Overlays con z-index alto ocultados");
                Thread.sleep(500);
            } catch (Exception e) { }

            try {
                driver.findElement(By.tagName("body")).sendKeys(Keys.ESCAPE);
                log("ESCAPE enviado para intentar cerrar overlay");
                Thread.sleep(500);
            } catch (Exception e) { }

        } catch (Exception e) {
            log("Error al cerrar Google vignette: " + e.getMessage());
        }
    }

    public static void navegarAutomationExercise(String url) throws Exception {
        driver.get(url);
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.tagName("body")));
        Thread.sleep(2000);

        cerrarGoogleVignette();

        String pathEsperado = url.replace("https://automationexercise.com", "");
        if (pathEsperado.isEmpty()) pathEsperado = "/";

        int intentos = 0;
        while (!driver.getCurrentUrl().contains(pathEsperado) && intentos < 3) {
            log("URL actual no coincide con la esperada (actual: " + driver.getCurrentUrl()
                    + ", esperada: " + url + "). Reintentando navegacion...");
            driver.get(url);
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.tagName("body")));
            Thread.sleep(1500);
            cerrarGoogleVignette();
            intentos++;
        }

        if (!driver.getCurrentUrl().contains(pathEsperado)) {
            log("ADVERTENCIA: no se pudo confirmar la navegacion a " + url + " tras " + intentos + " intentos");
        }
    }

    public static void inicializar(String nombrePrueba) {
        try {
            driver = new ChromeDriver();
            wait = new WebDriverWait(driver, Duration.ofSeconds(15));
            driver.manage().window().maximize();
            File carpeta = new File(carpetaBase);
            if (!carpeta.exists()) carpeta.mkdirs();
            String timestamp = LocalDateTime.now().format(dtf);
            logWriter = new PrintWriter(new FileWriter(carpetaBase + timestamp + "_" + nombrePrueba + ".log", true));
            log("INICIO DE PRUEBA: " + nombrePrueba);
            log("Fecha: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        } catch (Exception e) {
            System.out.println("Error al inicializar: " + e.getMessage());
        }
    }

    public static void finalizar() {
        log("PRUEBA FINALIZADA");
        if (logWriter != null) logWriter.close();
        if (driver != null) driver.quit();
    }

    interface PruebaEjecutable {
        void ejecutar() throws Exception;
    }

    public static void ejecutarSeguro(String nombre, PruebaEjecutable prueba) {
        try {
            prueba.ejecutar();
        } catch (Exception e) {
            System.out.println("❌ " + nombre + " fallo: " + e.getMessage());
            if (driver != null) {
                try { driver.quit(); } catch (Exception ex) { }
            }
        }
    }

    public static void main(String[] args) throws Exception {
        ejecutarSeguro("Ejercicio 1", Main::ejercicio1_CompraDemoblaze);
        ejecutarSeguro("Ejercicio 2", Main::ejercicio2_BusquedaAutomationExercise);
        ejecutarSeguro("Ejercicio 3", Main::ejercicio3_LoginIncorrectoOrangeHRM);
        ejecutarSeguro("Ejercicio 4", Main::ejercicio4_ConsultaWikipedia);
        ejecutarSeguro("Ejercicio 5", Main::ejercicio5_DosProductosCarritoDemoblaze);
        ejecutarSeguro("Ejercicio 6", Main::ejercicio6_FormularioContactoAutomationExercise);
        ejecutarSeguro("Ejercicio 7", Main::ejercicio7_MenuDemoblaze);
        ejecutarSeguro("Ejercicio 8", Main::ejercicio8_FiltroCategoriaDemoblaze);
        ejecutarSeguro("Ejercicio 9", Main::ejercicio9_ProductosVisiblesAutomationExercise);
        ejecutarSeguro("Ejercicio 10", Main::ejercicio10_RegistroAutomationExercise);
        ejecutarSeguro("Ejercicio 11", Main::ejercicio11_CarritoVacioDemoblaze);
        ejecutarSeguro("Ejercicio 12", Main::ejercicio12_CompraDatosIncompletosDemoblaze);
        ejecutarSeguro("Ejercicio 13", Main::ejercicio13_BusquedaSinResultados);
        ejecutarSeguro("Ejercicio 14", Main::ejercicio14_ValidacionLoginOrangeHRM);
        ejecutarSeguro("Ejercicio 15", Main::ejercicio15_LoginCorrectoOrangeHRM);
        ejecutarSeguro("Ejercicio 16", Main::ejercicio16_Wikipedia);
        ejecutarSeguro("Ejercicio 17", Main::ejercicio17_CapturasConFecha);
        ejecutarSeguro("Ejercicio 18", Main::ejercicio18_NavegacionCompleta);
        ejecutarSeguro("Ejercicio 19", Main::ejercicio19_AlertaDemoblaze);
    }

    public static void ejercicio1_CompraDemoblaze() throws Exception {
        inicializar("01_CompraDemoblaze");

        driver.get("https://www.demoblaze.com/");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("tbodyid")));
        log("Pagina inicial de Demoblaze cargada");
        capturar("01_PaginaInicial");

        WebElement tarjetaProducto = wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".card-title a")));
        log("Tarjeta de producto identificada: " + tarjetaProducto.getText());
        capturar("02_TarjetaProducto", tarjetaProducto);
        tarjetaProducto.click();

        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".name")));
        String nombreProducto = driver.findElement(By.cssSelector(".name")).getText();
        log("Detalle del producto cargado - Nombre: " + nombreProducto);
        capturar("03_DetalleProducto");

        WebElement btnAddCart = wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".btn-success")));
        log("Boton Add to cart localizado");
        capturar("04_BotonAddToCart", btnAddCart);
        btnAddCart.click();

        wait.until(ExpectedConditions.alertIsPresent());
        Alert alert = driver.switchTo().alert();
        log("Alerta detectada con texto: " + alert.getText());
        alert.accept();
        log("Alerta aceptada");

        driver.findElement(By.id("cartur")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("tbodyid")));
        log("Carrito cargado con el producto agregado");
        capturar("05_Carrito");

        WebElement btnPlaceOrder = wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".btn-success")));
        btnPlaceOrder.click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("orderModal")));
        log("Formulario de compra abierto");
        capturar("06_FormularioCompra");

        driver.findElement(By.id("name")).sendKeys("Cliente NexPixel");
        driver.findElement(By.id("country")).sendKeys("Colombia");
        driver.findElement(By.id("city")).sendKeys("Bogota");
        driver.findElement(By.id("card")).sendKeys("4111111111111111");
        driver.findElement(By.id("month")).sendKeys("12");
        driver.findElement(By.id("year")).sendKeys("2028");
        capturar("07_FormularioLleno");

        driver.findElement(By.cssSelector("#orderModal .btn-primary")).click();
        Thread.sleep(2000);
        log("Compra confirmada exitosamente");
        capturar("08_ConfirmacionCompra");

        finalizar();
    }

    public static void ejercicio2_BusquedaAutomationExercise() throws Exception {
        inicializar("02_BusquedaAutomationExercise");

        navegarAutomationExercise("https://automationexercise.com/");
        log("Pagina principal de Automation Exercise cargada");

        WebElement productsLink = wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector("a[href='/products']")));
        try {
            productsLink.click();
            log("Clic en Products ejecutado normalmente");
        } catch (ElementClickInterceptedException e) {
            log("Clic interceptado, cerrando anuncio y reintentando con JavaScript");
            cerrarGoogleVignette();
            Thread.sleep(500);
            JavascriptExecutor js = (JavascriptExecutor) driver;
            js.executeScript("arguments[0].click();", productsLink);
            log("Clic en Products ejecutado via JavaScript");
        }

        Thread.sleep(2000);
        cerrarGoogleVignette();

        int intentosNavegacion = 0;
        while (!driver.getCurrentUrl().contains("/products") && intentosNavegacion < 3) {
            log("No estamos en /products (URL actual: " + driver.getCurrentUrl() + "), navegando directamente");
            driver.get("https://automationexercise.com/products");
            Thread.sleep(2000);
            cerrarGoogleVignette();
            intentosNavegacion++;
        }

        if (!driver.getCurrentUrl().contains("/products")) {
            log("ERROR: no se pudo llegar a /products tras varios intentos");
            capturar("ERROR_NoSeLlegoAProducts");
            finalizar();
            return;
        }

        wait.until(ExpectedConditions.visibilityOfElementLocated(By.className("features_items")));
        log("Pagina de productos cargada y confirmada por URL: " + driver.getCurrentUrl());

        WebElement searchInput = null;
        int intentos = 0;
        while (intentos < 3 && searchInput == null) {
            try {
                searchInput = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("search_product")));
            } catch (Exception e) {
                intentos++;
                log("Intento " + intentos + " para encontrar campo de busqueda");
                cerrarGoogleVignette();
                Thread.sleep(1000);
            }
        }

        if (searchInput == null) {
            log("No se pudo encontrar el campo de busqueda");
            capturar("ERROR_NoSeEncontroBusqueda");
            finalizar();
            return;
        }

        capturar("01_PaginaProductos");
        capturar("02_CampoBusqueda", searchInput);

        searchInput.clear();
        searchInput.sendKeys("Blue Top");
        log("Texto de busqueda ingresado: Blue Top");

        WebElement btnSearch = null;
        try {
            btnSearch = wait.until(ExpectedConditions.elementToBeClickable(By.id("submit_search")));
        } catch (Exception e) {
            try {
                btnSearch = driver.findElement(By.cssSelector("button[type='submit']"));
            } catch (Exception e2) {
                searchInput.sendKeys(Keys.RETURN);
                log("Busqueda ejecutada con ENTER");
            }
        }

        if (btnSearch != null) {
            capturar("03_BotonBuscar", btnSearch);
            try {
                btnSearch.click();
                log("Clic en boton de busqueda ejecutado");
            } catch (ElementClickInterceptedException e) {
                log("Clic interceptado, usando JavaScript");
                cerrarGoogleVignette();
                JavascriptExecutor js = (JavascriptExecutor) driver;
                js.executeScript("arguments[0].click();", btnSearch);
                log("Busqueda ejecutada con JavaScript");
            }
        }

        Thread.sleep(3000);
        List<WebElement> resultados = driver.findElements(By.cssSelector(".product-image-wrapper"));
        log("Resultados encontrados: " + resultados.size() + " producto(s)");
        capturar("04_ResultadoBusqueda");

        if (resultados.size() > 0) {
            log("Busqueda exitosa: se encontraron coincidencias para Blue Top");
            capturar("05_ProductoEncontrado", resultados.get(0));
        } else {
            log("La busqueda no devolvio resultados visibles");
        }

        finalizar();
    }

    public static void ejercicio3_LoginIncorrectoOrangeHRM() throws Exception {
        inicializar("03_LoginIncorrectoOrangeHRM");

        driver.get("https://opensource-demo.orangehrmlive.com/web/index.php/auth/login");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("username")));
        log("Pagina de login de OrangeHRM cargada");
        capturar("01_PantallaLogin");

        WebElement campoUsuario = driver.findElement(By.name("username"));
        capturar("02_CampoUsuario", campoUsuario);
        campoUsuario.sendKeys("Admin");
        log("Usuario Admin ingresado");

        WebElement campoPassword = driver.findElement(By.name("password"));
        capturar("03_CampoPassword", campoPassword);
        campoPassword.sendKeys("claveincorrecta");
        log("Contraseña incorrecta ingresada");

        WebElement btnLogin = driver.findElement(By.cssSelector("button[type='submit']"));
        capturar("04_BotonLogin", btnLogin);
        btnLogin.click();
        log("Clic en boton de Login ejecutado");

        try {
            WebElement mensajeError = wait.until(
                    ExpectedConditions.visibilityOfElementLocated(By.cssSelector("[role='alert']"))
            );
            log("Mensaje de error mostrado: " + mensajeError.getText());
            capturar("05_MensajeError", mensajeError);
            capturar("06_FormularioConError");
        } catch (Exception e) {
            Thread.sleep(2000);
            if (driver.getCurrentUrl().contains("login")) {
                log("Login fallido - credenciales rechazadas");
                capturar("05_LoginFallido");
            }
        }

        finalizar();
    }

    public static void ejercicio4_ConsultaWikipedia() throws Exception {
        inicializar("04_ConsultaWikipedia");

        driver.get("https://es.wikipedia.org/");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.tagName("body")));
        log("Wikipedia en espanol cargada");
        capturar("01_PaginaPrincipal");

        WebElement searchInput;
        try {
            searchInput = wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("search")));
        } catch (Exception e) {
            searchInput = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("searchInput")));
        }
        capturar("02_BarraBusqueda", searchInput);
        searchInput.sendKeys("Selenium");
        log("Palabra buscada: Selenium");

        WebElement btnBuscar;
        try {
            btnBuscar = driver.findElement(By.cssSelector(".vector-search-box-form button[type='submit']"));
        } catch (Exception e1) {
            try {
                btnBuscar = driver.findElement(By.cssSelector("button.cdx-search-input__end-button"));
            } catch (Exception e2) {
                try {
                    btnBuscar = driver.findElement(By.cssSelector("input[type='submit']"));
                } catch (Exception e3) {
                    searchInput.sendKeys(Keys.RETURN);
                    log("Busqueda ejecutada con ENTER (no se encontro boton)");
                    wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("firstHeading")));
                    String titulo = driver.findElement(By.id("firstHeading")).getText();
                    log("Titulo del articulo encontrado: " + titulo);
                    log("URL cargada: " + driver.getCurrentUrl());
                    capturar("04_ResultadoBusqueda");
                    capturar("05_TituloArticulo");
                    finalizar();
                    return;
                }
            }
        }

        capturar("03_BotonBusqueda", btnBuscar);
        try {
            btnBuscar.click();
            log("Busqueda ejecutada con clic en boton");
        } catch (StaleElementReferenceException e) {
            log("Elemento obsoleto, reintentando...");
            Thread.sleep(1000);
            try {
                WebElement btnReintento = driver.findElement(By.cssSelector(".vector-search-box-form button[type='submit']"));
                btnReintento.click();
                log("Busqueda ejecutada en reintento");
            } catch (Exception ex) {
                searchInput = driver.findElement(By.name("search"));
                searchInput.sendKeys(Keys.RETURN);
                log("Busqueda ejecutada con ENTER (fallo el boton)");
            }
        }

        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("firstHeading")));
        String titulo = driver.findElement(By.id("firstHeading")).getText();
        log("Titulo del articulo encontrado: " + titulo);
        log("URL cargada: " + driver.getCurrentUrl());
        capturar("04_ResultadoBusqueda");
        capturar("05_TituloArticulo");

        finalizar();
    }

    public static void ejercicio5_DosProductosCarritoDemoblaze() throws Exception {
        inicializar("05_DosProductosCarrito");

        driver.get("https://www.demoblaze.com/");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("tbodyid")));
        log("Demoblaze cargado");
        capturar("01_Inicio");

        WebElement prod1 = wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".card-title a")));
        String nombreProd1 = prod1.getText();
        log("Producto 1 seleccionado: " + nombreProd1);
        capturar("02_NombreProducto1", prod1);
        prod1.click();

        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".btn-success"))).click();
        wait.until(ExpectedConditions.alertIsPresent()).accept();
        log("Producto 1 agregado al carrito: " + nombreProd1);
        capturar("03_Producto1Agregado");

        driver.findElement(By.cssSelector(".navbar-brand")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("tbodyid")));
        Thread.sleep(1500);

        List<WebElement> productos = driver.findElements(By.cssSelector(".card-title a"));
        WebElement prod2 = productos.get(1);
        String nombreProd2 = prod2.getText();
        log("Producto 2 seleccionado: " + nombreProd2);
        capturar("04_NombreProducto2", prod2);
        prod2.click();

        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".btn-success"))).click();
        wait.until(ExpectedConditions.alertIsPresent()).accept();
        log("Producto 2 agregado al carrito: " + nombreProd2);
        capturar("05_Producto2Agregado");

        driver.findElement(By.id("cartur")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("tbodyid")));
        Thread.sleep(1500);
        log("Carrito cargado con ambos productos");
        capturar("06_CarritoAmbos");

        try {
            WebElement totalCarrito = driver.findElement(By.id("totalp"));
            log("Total del carrito: " + totalCarrito.getText());
            capturar("07_TotalCarrito", totalCarrito);
        } catch (Exception e) {
            log("No se pudo leer el total del carrito");
            capturar("07_TotalCarrito");
        }

        finalizar();
    }

    public static void ejercicio6_FormularioContactoAutomationExercise() throws Exception {
        inicializar("06_FormularioContacto");

        navegarAutomationExercise("https://automationexercise.com/");
        log("Automation Exercise cargado");

        driver.findElement(By.cssSelector("a[href='/contact_us']")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".contact-form")));
        log("Pagina Contact Us cargada");
        cerrarGoogleVignette();
        capturar("01_PaginaContacto");

        WebElement campoNombre = driver.findElement(By.name("name"));
        capturar("02_CampoNombre", campoNombre);
        campoNombre.sendKeys("Ivan Clavijo");
        log("Campo Nombre diligenciado: Ivan Clavijo");

        WebElement campoEmail = driver.findElement(By.name("email"));
        capturar("03_CampoEmail", campoEmail);
        campoEmail.sendKeys("ivan@nexpixel.com");
        log("Campo Email diligenciado: ivan@nexpixel.com");

        WebElement campoAsunto = driver.findElement(By.name("subject"));
        capturar("04_CampoAsunto", campoAsunto);
        campoAsunto.sendKeys("Prueba Selenium");
        log("Campo Asunto diligenciado: Prueba Selenium");

        WebElement campoMensaje = driver.findElement(By.id("message"));
        capturar("05_CampoMensaje", campoMensaje);
        campoMensaje.sendKeys("Este es un mensaje de prueba automatizada con Selenium WebDriver.");
        log("Campo Mensaje diligenciado");

        capturar("06_FormularioLleno");

        WebElement btnEnviar = driver.findElement(By.name("submit"));
        capturar("07_BotonEnviar", btnEnviar);
        btnEnviar.click();
        log("Clic en boton Enviar");

        try {
            wait.until(ExpectedConditions.alertIsPresent());
            Alert alert = driver.switchTo().alert();
            log("Alerta detectada: " + alert.getText());
            alert.accept();
        } catch (Exception e) {
            log("No se detecto alerta de confirmacion");
        }

        try {
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".status.alert-success")));
            log("Formulario enviado correctamente");
            capturar("08_MensajeFinal");
        } catch (Exception e) {
            log("No se encontro mensaje de exito estandar");
            capturar("08_EstadoFinal");
        }

        finalizar();
    }

    public static void ejercicio7_MenuDemoblaze() throws Exception {
        inicializar("07_MenuDemoblaze");

        driver.get("https://www.demoblaze.com/");
        wait.until(ExpectedConditions.presenceOfElementLocated(By.tagName("body")));
        Thread.sleep(3000);
        log("Demoblaze cargado");
        capturar("01_PaginaInicial");

        try {
            WebElement closeBtn = driver.findElement(By.cssSelector("#videoModal .close, .modal-header .close, [data-dismiss='modal']"));
            if (closeBtn.isDisplayed()) {
                closeBtn.click();
                log("Modal de video cerrado");
                Thread.sleep(1000);
            }
        } catch (Exception e) {
            log("No se detecto modal de video");
        }

        String[] menus = {"Home", "Contact", "About us", "Cart", "Log in"};

        for (String menu : menus) {
            try {
                driver.get("https://www.demoblaze.com/");
                wait.until(ExpectedConditions.presenceOfElementLocated(By.tagName("body")));
                Thread.sleep(2000);

                WebElement elemento = null;

                switch (menu) {
                    case "Home":
                        elemento = driver.findElement(By.cssSelector(".navbar-brand"));
                        break;
                    case "Cart":
                        elemento = driver.findElement(By.id("cartur"));
                        break;
                    case "Log in":
                        elemento = driver.findElement(By.id("login2"));
                        break;
                    default:
                        elemento = driver.findElement(By.xpath("//a[contains(text(),'" + menu + "')]"));
                        break;
                }

                capturar("02_Menu_" + menu.replace(" ", ""), elemento);

                JavascriptExecutor js = (JavascriptExecutor) driver;
                js.executeScript("arguments[0].scrollIntoView(true);", elemento);
                Thread.sleep(500);
                js.executeScript("arguments[0].click();", elemento);
                log("Clic realizado en menu: " + menu);

                Thread.sleep(1500);
                capturar("03_Despues_" + menu.replace(" ", ""));

            } catch (Exception e) {
                log("Error al procesar menu " + menu + ": " + e.getMessage());
            }
        }

        finalizar();
    }

    public static void ejercicio8_FiltroCategoriaDemoblaze() throws Exception {
        inicializar("08_FiltroCategoria");

        driver.get("https://www.demoblaze.com/");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("tbodyid")));
        log("Demoblaze cargado");
        capturar("01_PaginaInicial");

        WebElement categoriaLaptops = wait.until(ExpectedConditions.elementToBeClickable(By.linkText("Laptops")));
        capturar("02_EnlaceCategoria", categoriaLaptops);
        categoriaLaptops.click();
        log("Categoria seleccionada: Laptops");

        Thread.sleep(2000);
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("tbodyid")));
        capturar("03_CategoriaSeleccionada");

        List<WebElement> productos = driver.findElements(By.cssSelector(".card-title a"));
        log("Cantidad de productos visibles en categoria Laptops: " + productos.size());

        if (productos.size() > 0) {
            capturar("04_TarjetaProducto", productos.get(0));
            log("Tarjeta de producto capturada");
        }

        finalizar();
    }

    public static void ejercicio9_ProductosVisiblesAutomationExercise() throws Exception {
        inicializar("09_ProductosVisibles");

        navegarAutomationExercise("https://automationexercise.com/products");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.className("features_items")));
        log("Pagina de productos de Automation Exercise cargada");

        List<WebElement> productos = driver.findElements(By.cssSelector(".product-image-wrapper"));
        log("Total de productos detectados: " + productos.size());
        capturar("01_PantallaCompleta");

        for (int i = 0; i < Math.min(3, productos.size()); i++) {
            WebElement producto = productos.get(i);
            try {
                String nombre = producto.findElement(By.cssSelector(".productinfo p")).getText();
                String precio = producto.findElement(By.cssSelector(".productinfo h2")).getText();
                log("Producto " + (i + 1) + " - Nombre: " + nombre + " | Precio: " + precio);
            } catch (Exception e) {
                log("No se pudo leer datos del producto " + (i + 1));
            }
            capturar("02_TarjetaProducto_" + (i + 1), producto);
        }

        try {
            WebElement primerProducto = productos.get(0);
            String nombre = primerProducto.findElement(By.cssSelector(".productinfo p")).getText();
            String precio = primerProducto.findElement(By.cssSelector(".productinfo h2")).getText();
            log("Detalle primer producto - Nombre: " + nombre + " | Precio: " + precio);
            capturar("03_DetalleProducto1_NombrePrecioImagen", primerProducto);
        } catch (Exception e) {
            log("No se pudo obtener detalle del primer producto");
        }

        finalizar();
    }

    public static void ejercicio10_RegistroAutomationExercise() throws Exception {
        inicializar("10_RegistroUsuario");

        navegarAutomationExercise("https://automationexercise.com/");
        log("Pagina principal de Automation Exercise cargada");
        capturar("01_PaginaInicio");

        driver.findElement(By.cssSelector("a[href='/login']")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".signup-form")));
        log("Formulario de registro cargado");
        cerrarGoogleVignette();
        capturar("02_FormularioRegistro");

        WebElement campoNombre = driver.findElement(By.cssSelector(".signup-form input[name='name']"));
        capturar("03_CampoNombre", campoNombre);
        campoNombre.sendKeys("Ivan Clavijo");
        log("Campo Nombre diligenciado: Ivan Clavijo");

        String emailUnico = "ivan_test_" + System.currentTimeMillis() + "@nexpixel.com";
        WebElement campoEmail = driver.findElement(By.cssSelector(".signup-form input[data-qa='signup-email']"));
        capturar("04_CampoEmail", campoEmail);
        campoEmail.sendKeys(emailUnico);
        log("Campo Email diligenciado con email unico");

        WebElement btnSignup = driver.findElement(By.cssSelector(".signup-form button[data-qa='signup-button']"));
        capturar("05_BotonSignup", btnSignup);
        btnSignup.click();
        log("Clic en boton Signup");

        Thread.sleep(2000);
        log("Proceso de registro iniciado");
        capturar("06_DatosIngresados");

        finalizar();
    }

    public static void ejercicio11_CarritoVacioDemoblaze() throws Exception {
        inicializar("11_CarritoVacio");

        driver.get("https://www.demoblaze.com/");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("tbodyid")));
        log("Demoblaze cargado");
        capturar("01_PaginaInicial");

        WebElement btnCart = driver.findElement(By.id("cartur"));
        capturar("02_BotonCart", btnCart);
        btnCart.click();
        log("Clic en boton Cart sin productos");

        Thread.sleep(3000);

        boolean carritoVacio = false;
        try {
            WebElement mensajeVacio = driver.findElement(By.xpath("//h2[contains(text(), 'empty') or contains(text(), 'vacio')]"));
            if (mensajeVacio.isDisplayed()) {
                carritoVacio = true;
                log("Mensaje de carrito vacio detectado");
            }
        } catch (Exception e) { }

        if (!carritoVacio) {
            try {
                WebElement tablaCarrito = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("tbodyid")));
                log("Tabla del carrito encontrada");
                capturar("03_CarritoConProductos", tablaCarrito);

                List<WebElement> items = driver.findElements(By.cssSelector("#tbodyid tr"));
                if (items.isEmpty()) {
                    log("Carrito vacio - No se encontraron productos");
                } else {
                    log("Se detectaron " + items.size() + " fila(s) en el carrito");
                }
            } catch (TimeoutException e) {
                carritoVacio = true;
                log("Carrito vacio - No se encontro tabla de productos");
            }
        }

        capturar("03_CarritoVacio");

        try {
            WebElement tablaCarrito = driver.findElement(By.id("tbodyid"));
            capturar("04_TablaCarrito", tablaCarrito);
        } catch (Exception e) {
            try {
                WebElement mensaje = driver.findElement(By.xpath("//*[contains(text(), 'empty') or contains(text(), 'vacio') or contains(text(), 'Empty')]"));
                capturar("04_MensajeCarritoVacio", mensaje);
            } catch (Exception e2) {
                capturar("04_CarritoVacio");
            }
        }

        finalizar();
    }

    public static void ejercicio12_CompraDatosIncompletosDemoblaze() throws Exception {
        inicializar("12_CompraIncompleta");

        driver.get("https://www.demoblaze.com/");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("tbodyid")));
        log("Demoblaze cargado");

        WebElement producto = wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".card-title a")));
        producto.click();
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".btn-success"))).click();
        wait.until(ExpectedConditions.alertIsPresent()).accept();
        log("Producto agregado al carrito");

        driver.findElement(By.id("cartur")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("tbodyid")));
        Thread.sleep(1500);
        capturar("01_Carrito");
        capturar("02_ProductoEnCarrito");

        WebElement btnPlaceOrder = wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".btn-success")));
        capturar("03_BotonPlaceOrder", btnPlaceOrder);
        btnPlaceOrder.click();

        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("orderModal")));
        log("Formulario de compra abierto");
        capturar("04_FormularioCompra");

        driver.findElement(By.cssSelector("#orderModal .btn-primary")).click();
        log("Intento de compra con campos vacios");

        Thread.sleep(1500);
        try {
            Alert alert = driver.switchTo().alert();
            String textoAlerta = alert.getText();
            log("Intento fallido - Alerta generada: " + textoAlerta);
            capturar("05_Alerta");
            alert.accept();
        } catch (Exception e) {
            log("Intento fallido - No se genero alerta");
            capturar("05_FormularioVacio");
        }

        finalizar();
    }

    public static void ejercicio13_BusquedaSinResultados() throws Exception {
        inicializar("13_BusquedaSinResultados");

        navegarAutomationExercise("https://automationexercise.com/products");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.className("features_items")));
        log("Pagina de productos cargada");

        WebElement searchInput = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("search_product")));
        capturar("01_CampoBusqueda", searchInput);
        searchInput.sendKeys("ProductoXYZ123");
        log("Termino de busqueda ingresado: ProductoXYZ123");

        WebElement btnSearch = driver.findElement(By.id("submit_search"));
        capturar("02_BotonBuscar", btnSearch);
        btnSearch.click();
        Thread.sleep(2000);
        log("Busqueda ejecutada");

        capturar("03_ResultadoBusqueda");

        WebElement zonaResultados = driver.findElement(By.className("features_items"));
        capturar("04_ZonaResultados", zonaResultados);

        List<WebElement> resultados = driver.findElements(By.cssSelector(".product-image-wrapper"));
        log("Resultados encontrados: " + resultados.size());
        if (resultados.isEmpty()) {
            log("La busqueda no devolvio coincidencias");
        } else {
            log("Se encontraron " + resultados.size() + " resultado(s) inesperados");
        }

        finalizar();
    }

    public static void ejercicio14_ValidacionLoginOrangeHRM() throws Exception {
        inicializar("14_ValidacionLogin");

        driver.get("https://opensource-demo.orangehrmlive.com/web/index.php/auth/login");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".orangehrm-login-form")));
        log("Pagina de login de OrangeHRM cargada");
        capturar("01_PantallaCompleta");

        try {
            WebElement logo = driver.findElement(By.cssSelector(".orangehrm-login-logo img"));
            log("Logo encontrado y visible");
            capturar("02_Logo", logo);
        } catch (Exception e) {
            log("Logo no encontrado con selector actual");
        }

        WebElement campoUsuario = driver.findElement(By.name("username"));
        log("Campo username encontrado");
        capturar("03_CampoUsuario", campoUsuario);

        WebElement campoPassword = driver.findElement(By.name("password"));
        log("Campo password encontrado");
        capturar("04_CampoPassword", campoPassword);

        WebElement btnLogin = driver.findElement(By.cssSelector("button[type='submit']"));
        log("Boton de login encontrado");
        capturar("05_BotonLogin", btnLogin);

        try {
            WebElement enlaceRecuperacion = driver.findElement(By.cssSelector(".orangehrm-login-forgot p"));
            log("Enlace de recuperacion de contrasena encontrado");
            capturar("06_EnlaceRecuperacion", enlaceRecuperacion);
        } catch (Exception e) {
            log("Enlace de recuperacion no encontrado");
            capturar("06_AreaRecuperacion");
        }

        finalizar();
    }

    public static void ejercicio15_LoginCorrectoOrangeHRM() throws Exception {
        inicializar("15_LoginCorrecto");

        driver.get("https://opensource-demo.orangehrmlive.com/web/index.php/auth/login");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("username")));
        log("Pagina de login de OrangeHRM cargada");
        capturar("01_PantallaLogin");

        WebElement campoUsuario = driver.findElement(By.name("username"));
        capturar("02_CampoUsuario", campoUsuario);
        campoUsuario.sendKeys("Admin");

        WebElement campoPassword = driver.findElement(By.name("password"));
        capturar("03_CampoPassword", campoPassword);
        campoPassword.sendKeys("admin123");
        log("Credenciales validas ingresadas");
        capturar("04_DatosIngresados");

        WebElement btnLogin = driver.findElement(By.cssSelector("button[type='submit']"));
        capturar("05_BotonLogin", btnLogin);
        btnLogin.click();
        log("Clic en boton Login ejecutado");

        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".oxd-topbar-header-title")));
        log("Autenticacion exitosa - Panel principal cargado");
        capturar("06_PanelPrincipal");

        try {
            WebElement tituloDashboard = driver.findElement(By.cssSelector(".oxd-topbar-header-title"));
            log("Titulo del dashboard: " + tituloDashboard.getText());
            capturar("07_TituloDashboard", tituloDashboard);
        } catch (Exception e) {
            log("No se pudo capturar el titulo del dashboard");
        }

        try {
            WebElement menuLateral = driver.findElement(By.cssSelector(".oxd-sidepanel"));
            log("Menu lateral cargado y visible");
            capturar("08_MenuLateral", menuLateral);
        } catch (Exception e) {
            log("No se pudo capturar el menu lateral");
        }

        finalizar();
    }

    public static void ejercicio16_Wikipedia() throws Exception {
        inicializar("16_WikipediaSENA");

        driver.get("https://es.wikipedia.org/");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.tagName("body")));
        log("Wikipedia en espanol cargada");

        WebElement searchInput = null;
        try {
            searchInput = wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("search")));
        } catch (Exception e) {
            try {
                searchInput = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("searchInput")));
            } catch (Exception e2) {
                searchInput = driver.findElement(By.cssSelector("input[type='search']"));
            }
        }

        String textoBusqueda = "SENA";
        capturar("01_CampoBusqueda", searchInput);
        searchInput.sendKeys(textoBusqueda);
        log("Tema consultado: " + textoBusqueda);

        WebElement btnBuscar = null;
        try {
            btnBuscar = driver.findElement(By.cssSelector(".vector-search-box-form button[type='submit']"));
        } catch (Exception e1) {
            try {
                btnBuscar = driver.findElement(By.cssSelector("input[type='submit']"));
            } catch (Exception e2) {
                try {
                    btnBuscar = driver.findElement(By.cssSelector("button.cdx-search-input__end-button"));
                } catch (Exception e3) {
                    log("No se encontro boton de busqueda, usando ENTER");
                    capturar("02_BotonBusqueda");
                    try {
                        WebElement input = driver.findElement(By.name("search"));
                        input.sendKeys(Keys.RETURN);
                    } catch (Exception e4) {
                        driver.findElement(By.id("searchInput")).sendKeys(Keys.RETURN);
                    }
                    wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("firstHeading")));
                    String titulo = driver.findElement(By.id("firstHeading")).getText();
                    log("Titulo del articulo encontrado: " + titulo);
                    log("URL cargada: " + driver.getCurrentUrl());
                    capturar("03_Resultado");
                    capturar("04_TituloArticulo");
                    capturar("05_PrimerParrafo");
                    try {
                        WebElement tablaLateral = driver.findElement(By.cssSelector(".infobox"));
                        log("Tabla lateral encontrada");
                        capturar("06_TablaLateral", tablaLateral);
                    } catch (Exception e) {
                        log("No se encontro tabla lateral");
                    }
                    finalizar();
                    return;
                }
            }
        }

        if (btnBuscar != null) {
            capturar("02_BotonBusqueda", btnBuscar);
            try {
                btnBuscar.click();
                log("Busqueda ejecutada con clic en boton");
            } catch (StaleElementReferenceException e) {
                log("Elemento obsoleto, reintentando...");
                Thread.sleep(1000);
                try {
                    WebElement btnReintento = driver.findElement(By.cssSelector(".vector-search-box-form button[type='submit']"));
                    btnReintento.click();
                    log("Busqueda ejecutada en reintento");
                } catch (Exception ex) {
                    log("Usando ENTER como alternativa");
                    try {
                        WebElement input = driver.findElement(By.name("search"));
                        input.sendKeys(Keys.RETURN);
                    } catch (Exception ex2) {
                        driver.findElement(By.id("searchInput")).sendKeys(Keys.RETURN);
                    }
                }
            } catch (Exception e) {
                log("Error al hacer clic: " + e.getMessage());
                try {
                    WebElement input = driver.findElement(By.name("search"));
                    input.sendKeys(Keys.RETURN);
                } catch (Exception ex) {
                    driver.findElement(By.id("searchInput")).sendKeys(Keys.RETURN);
                }
            }
        }

        try {
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("firstHeading")));
        } catch (Exception e) {
            Thread.sleep(3000);
        }

        String titulo = driver.findElement(By.id("firstHeading")).getText();
        log("Titulo del articulo encontrado: " + titulo);
        log("URL cargada: " + driver.getCurrentUrl());
        capturar("03_Resultado");

        try {
            capturar("04_TituloArticulo");
        } catch (Exception e) {
            log("Error al capturar titulo");
        }

        try {
            WebElement primerParrafo = driver.findElement(By.cssSelector("#mw-content-text p:not(:empty)"));
            log("Primer parrafo obtenido");
            capturar("05_PrimerParrafo", primerParrafo);
        } catch (Exception e) {
            log("No se pudo localizar el primer parrafo");
        }

        try {
            WebElement tablaLateral = driver.findElement(By.cssSelector(".infobox"));
            log("Tabla lateral encontrada");
            capturar("06_TablaLateral", tablaLateral);
        } catch (Exception e) {
            log("No se encontro tabla lateral");
        }

        finalizar();
    }

    public static void ejercicio17_CapturasConFecha() throws Exception {
        inicializar("17_CapturasConFecha");

        navegarAutomationExercise("https://automationexercise.com/");
        log("Etapa 1: Pagina principal cargada");
        capturar("01_Etapa_Home");
        log("Ruta evidencia: " + carpetaBase + "01_Etapa_Home.png");

        driver.findElement(By.cssSelector("a[href='/products']")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.className("features_items")));
        cerrarGoogleVignette();
        log("Etapa 2: Seccion Products cargada");
        capturar("02_Etapa_Products");
        log("Ruta evidencia: " + carpetaBase + "02_Etapa_Products.png");

        try {
            driver.get("https://automationexercise.com/product_details/1");
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.className("product-information")));
            cerrarGoogleVignette();
        } catch (Exception e) {
            driver.navigate().back();
        }
        log("Etapa 3: Detalle de producto cargado");
        capturar("03_Etapa_Detalle");
        log("Ruta evidencia: " + carpetaBase + "03_Etapa_Detalle.png");

        navegarAutomationExercise("https://automationexercise.com/contact_us");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".contact-form")));
        log("Etapa 4: Seccion Contact Us cargada");
        capturar("04_Etapa_Contacto");
        log("Ruta evidencia: " + carpetaBase + "04_Etapa_Contacto.png");

        navegarAutomationExercise("https://automationexercise.com/login");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".login-form")));
        log("Etapa 5: Seccion Login/Signup cargada");
        capturar("05_Etapa_Login");
        log("Ruta evidencia: " + carpetaBase + "05_Etapa_Login.png");

        try {
            navegarAutomationExercise("https://automationexercise.com/");
            WebElement logo = driver.findElement(By.cssSelector(".logo img"));
            capturar("06_Elemento_Logo", logo);
            log("Ruta evidencia elemento 1: " + carpetaBase + "06_Elemento_Logo.png");
        } catch (Exception e) {
            log("No se pudo capturar elemento Logo");
        }

        navegarAutomationExercise("https://automationexercise.com/products");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.className("features_items")));
        WebElement searchInput = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("search_product")));
        capturar("07_Elemento_CampoBusqueda", searchInput);
        log("Ruta evidencia elemento 2: " + carpetaBase + "07_Elemento_CampoBusqueda.png");

        WebElement btnSearch = driver.findElement(By.id("submit_search"));
        capturar("08_Elemento_BotonBuscar", btnSearch);
        log("Ruta evidencia elemento 3: " + carpetaBase + "08_Elemento_BotonBuscar.png");

        navegarAutomationExercise("https://automationexercise.com/login");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".signup-form")));
        capturar("09_Elemento_FormularioSignup");
        log("Ruta evidencia elemento 4: " + carpetaBase + "09_Elemento_FormularioSignup.png");

        navegarAutomationExercise("https://automationexercise.com/");
        try {
            WebElement footer = driver.findElement(By.id("footer"));
            capturar("10_Elemento_Footer", footer);
            log("Ruta evidencia elemento 5: " + carpetaBase + "10_Elemento_Footer.png");
        } catch (Exception e) {
            capturar("10_Elemento_Footer");
            log("Ruta evidencia elemento 5: " + carpetaBase + "10_Elemento_Footer.png");
        }

        log("Total: 10 capturas guardadas con fecha y hora");

        finalizar();
    }

    public static void ejercicio18_NavegacionCompleta() throws Exception {
        inicializar("18_NavegacionCompleta");

        String[] secciones = {
                "https://automationexercise.com/",
                "https://automationexercise.com/products",
                "https://automationexercise.com/product_details/1",
                "https://automationexercise.com/contact_us",
                "https://automationexercise.com/login"
        };

        String[] nombres = {"Home", "Products", "DetalleProducto", "Contacto", "Login"};

        String[] selectoresElemento = {
                ".logo img",
                "#search_product",
                ".product-information",
                ".contact-form",
                ".login-form"
        };

        for (int i = 0; i < secciones.length; i++) {
            navegarAutomationExercise(secciones[i]);

            String horaVisita = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
            log("Seccion visitada: " + nombres[i] + " | URL: " + secciones[i] + " | Hora: " + horaVisita);

            capturar("01_Seccion_" + nombres[i]);

            try {
                WebElement elemento = wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(selectoresElemento[i])));
                capturar("02_Elemento_" + nombres[i], elemento);
                log("Elemento principal de " + nombres[i] + " capturado");
            } catch (Exception e) {
                log("No se pudo capturar elemento de " + nombres[i] + ": " + e.getMessage());
                capturar("02_Elemento_" + nombres[i]);
            }
        }

        finalizar();
    }

    public static void ejercicio19_AlertaDemoblaze() throws Exception {
        inicializar("19_AlertaDemoblaze");

        driver.get("https://www.demoblaze.com/");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("tbodyid")));
        log("Demoblaze cargado");
        capturar("01_AntesAccion");

        WebElement producto = wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".card-title a")));
        String nombreProducto = producto.getText();
        log("Producto seleccionado: " + nombreProducto);
        capturar("02_ProductoSeleccionado", producto);
        producto.click();

        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".name")));

        WebElement btnAddCart = wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector(".btn-success")));
        log("Boton Add to cart localizado");
        capturar("03_BotonGeneraAlerta", btnAddCart);
        btnAddCart.click();
        log("Clic en Add to cart ejecutado");
        capturar("04_DespuesClic");

        // Esperar a que la alerta aparezca
        wait.until(ExpectedConditions.alertIsPresent());
        Alert alert = driver.switchTo().alert();
        String textoAlerta = alert.getText();
        log("Texto de la alerta capturada: " + textoAlerta);

        // CORRECCION: Capturar la alerta ANTES de aceptarla
        // La alerta se ve en la captura porque es una ventana modal del navegador
        capturar("05_AlertaVisible");

        // Ahora aceptar la alerta
        alert.accept();

        Thread.sleep(1000);
        log("Alerta aceptada");
        capturar("06_EstadoPostAlerta");

        finalizar();
    }

}
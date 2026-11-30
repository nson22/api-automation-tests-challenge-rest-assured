import Entities.Booking;
import Entities.BookingDates;
import Entities.User;
import com.github.javafaker.Faker;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.ErrorLoggingFilter;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static io.restassured.config.LogConfig.logConfig;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;

public class BookingTests {
	private static RequestSpecification request;

	@BeforeAll
	public static void setup() {
		RestAssured.baseURI = "https://restful-booker.herokuapp.com";
		RestAssured.filters(new RequestLoggingFilter(), new ResponseLoggingFilter(), new ErrorLoggingFilter());

		request = new RequestSpecBuilder()
				.setContentType(ContentType.JSON)
				.setConfig(RestAssured.config()
						.logConfig(logConfig()
								.enableLoggingOfRequestAndResponseIfValidationFails()))
				.build();
	}

	@Test
	public void healthCheck() {
		given()
				.spec(request)
				.when()
				.get("/ping")
				.then()
				.assertThat()
				.statusCode(201);
	}

	@Test
	public void createToken() {
		Map<String, String> credentials = new HashMap<>();
		credentials.put("username", "admin");
		credentials.put("password", "password123");

		given()
				.spec(request)
				.body(credentials)
				.when()
				.post("/auth")
				.then()
				.assertThat()
				.statusCode(200)
				.body(matchesJsonSchemaInClasspath("authResponseSchema.json"));
	}

	@Test
	public void createBooking() {
		Booking novaReserva = generateNewRandomBooking();

		given()
				.spec(request)
				.body(novaReserva)
				.when()
				.post("/booking")
				.then()
				.assertThat()
				.statusCode(200)
				.body(matchesJsonSchemaInClasspath("createBookingResponseSchema.json"));
	}

	@Test
	public void getAllBookingsById() {
		given()
				.spec(request)
				.when()
				.get("/booking")
				.then()
				.assertThat()
				.statusCode(200)
				.contentType(ContentType.JSON)
				.body(matchesJsonSchemaInClasspath("getBookingByIdsSchema.json"))
				.body("size()", greaterThan(0));
	}

	@Test
	public void getAllBookingsByNames() {
		Booking novaReserva = generateNewRandomBooking();

		Integer id = given()
				.spec(request)
				.body(novaReserva)
				.when()
				.post("/booking")
				.then()
				.statusCode(200)
				.extract()
				.path("bookingid");

		given()
				.spec(request)
				.queryParam("firstname", novaReserva.getFirstname())
				.queryParam("lastname", novaReserva.getLastname())
				.when()
				.get("/booking")
				.then()
				.assertThat()
				.statusCode(200)
				.body("size()", greaterThan(0))
				.body("bookingid", hasItem(id));
	}

	@Test
	public void getAllBookingsByDates() {
		Booking novaReserva = generateNewRandomBooking();

		given()
				.spec(request)
				.queryParam("checkin", "2018-01-01")
				.queryParam("checkout", novaReserva.getBookingdates().getCheckout())
				.when()
				.get("/booking")
				.then()
				.assertThat()
				.statusCode(200)
				.body("size()", greaterThan(0));
	}

	@Test
	public void updateBooking() {
		String token = generateToken();
		int bookingId = generateNewBooking();
		Booking bookingAtualizado = generateNewRandomBooking();

		given()
				.spec(request)
				.header("Cookie", "token=" + token)
				.header("Accept", "application/json")
				.pathParam("id", bookingId)
				.body(bookingAtualizado)
				.when()
				.put("/booking/{id}")
				.then()
				.assertThat()
				.statusCode(200)
				.body(matchesJsonSchemaInClasspath("updateBookingResponseSchema.json"));
	}

	@Test
	public void updatePartialBooking() {
		String token = generateToken();
		int bookingId = generateNewBooking();
		Booking bookingUpadated = generateNewRandomBooking();

		given()
				.spec(request)
				.header("Cookie", "token=" + token)
				.header("Accept", "application/json")
				.pathParam("id", bookingId)
				.body(bookingUpadated)
				.when()
				.put("/booking/{id}")
				.then()
				.assertThat()
				.statusCode(200)
				.body(matchesJsonSchemaInClasspath("updateBookingResponseSchema.json"));
	}

	@Test
	public void deleteBooking() {
		String token = generateToken();
		int bookingId = generateNewBooking();
		Booking bookingAtualizado = generateNewRandomBooking();

		given()
				.spec(request)
				.header("Cookie", "token=" + token)
				.header("Accept", "application/json")
				.pathParam("id", bookingId)
				.body(bookingAtualizado)
				.when()
				.delete("/booking/{id}")
				.then()
				.assertThat()
				.statusCode(201);
	}

	private static String generateToken() {
		Map<String, String> credentials = Map.of("username", "admin", "password", "password123");
		return given().spec(request).body(credentials)
				.when().post("/auth")
				.then().statusCode(200).extract().path("token");
	}

	private static int generateNewBooking() {
		Booking novaReserva = generateNewRandomBooking();
		return given().spec(request).body(novaReserva)
				.when().post("/booking")
				.then().statusCode(200).extract().path("bookingid");
	}

	private static Booking generateNewRandomBooking() {
		Faker faker = new Faker();

		User user = new User(
				faker.name().username(),
				faker.name().firstName().replace("'", ""),
				faker.name().lastName().replace("'", ""),
				faker.internet().safeEmailAddress(),
				faker.internet().password(8, 10),
				faker.phoneNumber().cellPhone());

		BookingDates bookingDates = new BookingDates("2018-01-02", "2018-01-03");

		return new Booking(
				user,
				(float) faker.number().randomDouble(2, 50, 100000),
				true,
				bookingDates,
				"Breakfast");
	}
}

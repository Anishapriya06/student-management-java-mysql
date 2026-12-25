
package src;
import java.io.InputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.net.InetSocketAddress;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.sql.*;

public class StudentServer {

    private static final String DB_URL =
        "jdbc:mysql://localhost:3306/mydb";

    private static final String DB_USER = "root";

    private static final String DB_PASSWORD = "Anisha@123";

    public static void main(String[] args) throws IOException {

        HttpServer server = HttpServer.create(
            new InetSocketAddress(8080), 0
        );

        // ROUTE 1: GET STUDENTS
        server.createContext("/students", new StudentHandler());

        // ROUTE 2: OPENAPI DOCUMENTATION
        server.createContext("/openapi.json", new OpenApiHandler());

        // ROUTE 3: SWAGGER UI
        server.createContext("/swagger", new SwaggerHandler());
        
        server.start();

        System.out.println("Server started at port 8080");
    }

    // =====================================
    // ROUTE 1: GET STUDENTS
    // =====================================

  static class StudentHandler implements HttpHandler {

    @Override
    public void handle(HttpExchange exchange) throws IOException {

        String method = exchange.getRequestMethod();

        // POST request
        if (method.equalsIgnoreCase("POST")) {

            // Read JSON sent by client
            InputStream input = exchange.getRequestBody();

            BufferedReader reader = new BufferedReader(
                new InputStreamReader(input, StandardCharsets.UTF_8)
            );

            StringBuilder requestBody = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                requestBody.append(line);
            }

            // Convert JSON values into Java values
            String json = requestBody.toString();

            int id = Integer.parseInt(
                json.split("\"id\"\\s*:\\s*")[1].split("[,}]")[0].trim()
            );

            String name = json.split("\"name\"\\s*:\\s*\"")[1].split("\"")[0];

            int marks = Integer.parseInt(
                json.split("\"marks\"\\s*:\\s*")[1].split("[,}]")[0].trim()
            );

            // Insert student into database
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");

                Connection con = DriverManager.getConnection(
                    DB_URL, DB_USER, DB_PASSWORD
                );

                String query = "INSERT INTO STUDENT (id, name, marks) VALUES (?, ?, ?)";

                PreparedStatement ps = con.prepareStatement(query);

                ps.setInt(1, id);
                ps.setString(2, name);
                ps.setInt(3, marks);

                ps.executeUpdate();

                ps.close();
                con.close();

                sendResponse(exchange, 201,
                    "{\"message\":\"Student added successfully\"}");

            } catch (Exception e) {

                e.printStackTrace();

                sendResponse(exchange, 500,
                    "{\"error\":\"Unable to add student\"}");
            }

        }
        // PUT request
        else if (method.equalsIgnoreCase("PUT")) {

            try {

                // 1. Extract student ID from URL
                String path = exchange.getRequestURI().getPath();

                int id = Integer.parseInt(
                    path.substring("/students/".length())
                );

                // 2. Read JSON request body
                InputStream input = exchange.getRequestBody();

                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(input, StandardCharsets.UTF_8)
                );

                StringBuilder requestBody = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) {
                    requestBody.append(line);
                }

                String json = requestBody.toString();

                // 3. Extract name and marks
                String name = json.split("\"name\"\\s*:\\s*\"")[1]
                                .split("\"")[0];

                int marks = Integer.parseInt(
                    json.split("\"marks\"\\s*:\\s*")[1]
                        .split("[,}]")[0].trim()
                );

                // 4. Connect to database
                Class.forName("com.mysql.cj.jdbc.Driver");

                Connection con = DriverManager.getConnection(
                    DB_URL, DB_USER, DB_PASSWORD
                );

                // 5. Execute UPDATE query
                String query =
                    "UPDATE STUDENT SET name = ?, marks = ? WHERE id = ?";

                PreparedStatement ps = con.prepareStatement(query);

                ps.setString(1, name);
                ps.setInt(2, marks);
                ps.setInt(3, id);

                int rowsUpdated = ps.executeUpdate();

                // 6. Check whether student exists
                if (rowsUpdated > 0) {

                    sendResponse(exchange, 200,
                        "{\"message\":\"Student updated successfully\"}");

                } else {

                    sendResponse(exchange, 404,
                        "{\"error\":\"Student not found\"}");
                }

                ps.close();
                con.close();

            } catch (NumberFormatException e) {

                sendResponse(exchange, 400,
                    "{\"error\":\"Invalid student ID or marks\"}");

            } catch (Exception e) {

                e.printStackTrace();

                sendResponse(exchange, 500,
                    "{\"error\":\"Unable to update student\"}");
            }
        }
        
        // GET request
        else if (method.equalsIgnoreCase("GET")) {

    try {

        Class.forName("com.mysql.cj.jdbc.Driver");

        Connection con = DriverManager.getConnection(
            DB_URL, DB_USER, DB_PASSWORD
        );

        String query = "SELECT * FROM STUDENT";

        Statement stmt = con.createStatement();

        ResultSet rs = stmt.executeQuery(query);

        StringBuilder response = new StringBuilder();

        response.append("[");

        boolean first = true;

        while (rs.next()) {

            if (!first) {
                response.append(",");
            }

            int id = rs.getInt("id");
            String name = rs.getString("name");
            int marks = rs.getInt("marks");

            response.append("{");
            response.append("\"id\":").append(id).append(",");
            response.append("\"name\":\"")
                    .append(jsonEscape(name)).append("\",");
            response.append("\"marks\":").append(marks);
            response.append("}");

            first = false;
        }

        response.append("]");

        rs.close();
        stmt.close();
        con.close();

        sendResponse(exchange, 200, response.toString());

    } catch (Exception e) {

        e.printStackTrace();

        sendResponse(exchange, 500,
            "{\"error\":\"Unable to retrieve students\"}");
    }
}

        else {
            sendResponse(exchange, 405,
                "{\"error\":\"Method not allowed\"}");
        }
    }
}
    // =====================================
    // ROUTE 2: OPENAPI DOCUMENTATION
    // =====================================

    static class OpenApiHandler implements HttpHandler {

        @Override
        public void handle(HttpExchange exchange) throws IOException {

            String openApiJson = """
            {
              "openapi": "3.0.3",
              "info": {
                "title": "Student Management API",
                "version": "1.0.0",
                "description": "Student CRUD API using Java and JDBC"
              },
              "servers": [
                {
                  "url": "http://localhost:8080"
                }
              ],
              "paths": {
                "/students": {
                  "get": {
                    "summary": "Get all students",
                    "operationId": "getStudents",
                    "responses": {
                      "200": {
                        "description": "Students retrieved successfully",
                        "content": {
                          "application/json": {
                            "schema": {
                              "type": "array",
                              "items": {
                                "$ref": "#/components/schemas/Student"
                              }
                            }
                          }
                        }
                      },
                      "500": {
                        "description": "Internal server error"
                      }
                    }
                  },
                  "post": {
    "summary": "Add a new student",
    "requestBody": {
        "required": true,
        "content": {
            "application/json": {
                "schema": {
                    "type": "object",
                    "properties": {
                        "id": {
                            "type": "integer"
                        },
                        "name": {
                            "type": "string"
                        },
                        "marks": {
                            "type": "integer"
                        }
                    },
                    "required": ["id", "name", "marks"]
                }
            }
        }
    },
    "responses": {
        "201": {
            "description": "Student added successfully"
        },
        "500": {
            "description": "Unable to add student"
        }
    }
}

                },

                "/students/{id}": {
                    "put": {
                        "summary": "Update student details",
                        "parameters": [
                            {
                                "name": "id",
                                "in": "path",
                                "required": true,
                                "schema": {
                                    "type": "integer"
                                }
                            }
                        ],
                        "requestBody": {
                            "required": true,
                            "content": {
                                "application/json": {
                                    "schema": {
                                        "type": "object",
                                        "properties": {
                                            "name": {
                                                "type": "string"
                                            },
                                            "marks": {
                                                "type": "integer"
                                            }
                                        },
                                        "required": ["name", "marks"]
                                    }
                                }
                            }
                        },
                        "responses": {
                            "200": {
                                "description": "Student updated successfully"
                            },
                            "404": {
                                "description": "Student not found"
                            },
                            "500": {
                                "description": "Internal server error"
                            }
                        }
                    }
                }
              },
              "components": {
                "schemas": {
                  "Student": {
                    "type": "object",
                    "properties": {
                      "id": {
                        "type": "integer",
                        "example": 1
                      },
                      "name": {
                        "type": "string",
                        "example": "Rahul"
                      },
                      "marks": {
                        "type": "integer",
                        "example": 85
                      }
                    }
                  }
                }
              }
            }
            """;

            sendResponse(exchange, 200, openApiJson);
        }
    }

    // =====================================
    // ROUTE 3: SWAGGER UI
    // =====================================

    static class SwaggerHandler implements HttpHandler {

        @Override
        public void handle(HttpExchange exchange) throws IOException {

            String html = """
            <!DOCTYPE html>
            <html>
            <head>
                <title>Student Management API</title>

                <link rel="stylesheet"
                href="https://unpkg.com/swagger-ui-dist@5/swagger-ui.css">
            </head>

            <body>

                <div id="swagger-ui"></div>

                <script src="https://unpkg.com/swagger-ui-dist@5/swagger-ui-bundle.js">
                </script>

                <script>
                    SwaggerUIBundle({
                        url: "/openapi.json",
                        dom_id: "#swagger-ui"
                    });
                </script>

            </body>
            </html>
            """;

            byte[] bytes = html.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set(
                "Content-Type", "text/html; charset=UTF-8"
            );

            exchange.sendResponseHeaders(200, bytes.length);

            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    // =====================================
    // HELPER METHODS
    // =====================================

    private static String jsonEscape(String value) {

        if (value == null) return "";

        return value.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r")
                    .replace("\t", "\\t");
    }

    private static void sendResponse(
        HttpExchange exchange, int status, String response
    ) throws IOException {

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
            "Content-Type", "application/json; charset=UTF-8"
        );

        exchange.sendResponseHeaders(status, bytes.length);

        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}

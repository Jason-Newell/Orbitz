package com.jasondreamsofcode.model;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.time.LocalDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.json.JSONObject;


public class HorizonsAPIClient {
  // API Reference: https://ssd-api.jpl.nasa.gov/doc/horizons.html#center

  // Base URL for JPL Horizons API
  private static final String BASE_URL = "https://ssd.jpl.nasa.gov/api/horizons.api";

  /**
   * Fetches ephemeris data from JPL Horizons API for a given object.
   *
   * @param target    The target object (e.g., 'Mars', 'Sun', '399' for Earth, etc.)
   * @param location  The observer location code (e.g., '500@0' for geocentric, '500@10' for Moon-centered)
   * @param startTime The start time in ISO format (e.g., '2024-11-08T00:00:00')
   * @param stopTime  The stop time in ISO format (e.g., '2024-11-09T00:00:00')
   * @return          A JSON object containing ephemeris data
   * @throws Exception If an error occurs during the API request
   */
  public JSONObject getEphemeris(String target, String location, String startTime, String stopTime, String stepSize) throws Exception {
    // Construct query parameters
  
    String params = String.format(
      "?format=json"+
      "&COMMAND='%s'"+
      "&OBJ_DATA='YES'"+
      "&MAKE_EPHEM='YES'"+
      "&EPHEM_TYPE='VECTOR'"+
      "&CENTER='%s'"+
      "&START_TIME='%s'"+
      "&STOP_TIME='%s'"+
      "&STEP_SIZE='%s'",
      target, location, startTime, stopTime, stepSize
    );

    // Build the full URL using URI to avoid the deprecated URL(String) constructor
    URI uri = new URI(BASE_URL + params);
    URL url = uri.toURL();
    System.out.println("URL:" + url.toString());
    HttpURLConnection connection = (HttpURLConnection) url.openConnection();
      connection.setRequestMethod("GET");
      connection.setRequestProperty("Accept", "application/json");

      int responseCode = connection.getResponseCode();
      if (responseCode == HttpURLConnection.HTTP_OK) {
        BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
        String inputLine;
        StringBuilder response = new StringBuilder();

        while ((inputLine = in.readLine()) != null) { 
            response.append(inputLine);
        }
        in.close();

        // Parse response as JSON
        JSONObject jsonResponse = new JSONObject(response.toString());
        
        return jsonResponse;
      } else {
          throw new Exception("Failed to fetch data: HTTP error code " + responseCode);
      }
  }

  // parses some of the data in an effort to be useful. not all data is parsed
  public static JSONObject parseData(String data) {
    JSONObject result = new JSONObject();
    JSONObject geophysicalProperties = new JSONObject(); // some bodies use "GEOPHYSICAL PROPERTIES" and some use "PHYSICAL DATA"
    JSONObject physicalData = new JSONObject();          // for bodies that use "PHYSICAL DATA"
    JSONObject heliocentricOrbit = new JSONObject();
    JSONObject ephemerisInfo = new JSONObject();
    JSONObject vectorData = new JSONObject();

    String[] lines = data.split("\n");
    boolean inGeophysicalProperties = false;
    boolean inPhysicalData = false;
    boolean inHeliocentricOrbit = false;
    boolean inEphemerisInfo = false;
    boolean inVectorData = false;

    for (String line : lines) {
        line = line.trim();

        if (line.startsWith("GEOPHYSICAL PROPERTIES")) {
          System.out.println("Found GEOPHYSICAL PROPERTIES");
            inGeophysicalProperties = true;
            continue;
        }
        else if (line.startsWith("PHYSICAL DATA") || line.startsWith("PHYSICAL PROPERTIES")) {
          System.out.println("Found PHYSICAL DATA");
            inGeophysicalProperties = false;
            inPhysicalData = true;
            continue;
        } else if (line.startsWith("HELIOCENTRIC ORBIT CHARACTERISTICS")) {
          System.out.println("Found HELIOCENTRIC ORBIT CHARACTERISTICS");
            inGeophysicalProperties = false;
            inPhysicalData = false;
            inHeliocentricOrbit = true;
            continue;
        } else if (line.startsWith("Ephemeris")) {
          System.out.println("Found Ephemeris Information");
            inHeliocentricOrbit = false;
            inGeophysicalProperties = false;
            inPhysicalData = false;
            inEphemerisInfo = true;
            continue;
        } else if (line.startsWith("$$SOE")) {
          System.out.println("Found Vector Data");
            inEphemerisInfo = false;
            inHeliocentricOrbit = false;
            inGeophysicalProperties = false;
            inPhysicalData = false;
            inVectorData = true;
            continue;
        } else if (line.startsWith("$$EOE")) {
            inVectorData = false;
            continue;
        }

        if (inGeophysicalProperties) {
            Matcher matcher = Pattern.compile("^(.*?)(=\\s*([-+]?\\d*\\.?\\d+([eE][-+]?\\d+)?))(.*)$").matcher(line);
            if (matcher.find()) {
                String key = matcher.group(1).trim();
                BigDecimal value = new BigDecimal(matcher.group(3));
                geophysicalProperties.put(key, value);
            }
        } else if (inPhysicalData) {
            Matcher matcher = Pattern.compile("^(.*?)(=\\s*([-+]?\\d*\\.?\\d+([eE][-+]?\\d+)?))(.*)$").matcher(line);
            if (matcher.find()) {
                String key = matcher.group(1).trim();
                BigDecimal value = new BigDecimal(matcher.group(3));
                physicalData.put(key, value);
            }
        } else if (inHeliocentricOrbit) {
            Matcher matcher = Pattern.compile("^(.*?)(=\\s*([-+]?\\d*\\.?\\d+([eE][-+]?\\d+)?))(.*)$").matcher(line);
            if (matcher.find()) {
                String key = matcher.group(1).trim();
                BigDecimal value = new BigDecimal(matcher.group(3));
                heliocentricOrbit.put(key, value);
            }
        } else if (inEphemerisInfo) {
            Matcher matcher = Pattern.compile("^(.+?):\\s*(.+)$").matcher(line);
            if (matcher.find()) {
                String key = matcher.group(1).trim();
                String value = matcher.group(2).trim();
                ephemerisInfo.put(key, value);
            }
        } else if (inVectorData) {
            // Check for date line and initialize a new entry
            Matcher dateMatcher = Pattern.compile("^(\\d+\\.\\d+) = (A\\.D\\. .*?) TDB$").matcher(line);
            if (dateMatcher.find()) {
                String date = dateMatcher.group(2).trim();
                vectorData.put(date, new JSONObject());
            } else {
                // Parse vector values for the current date
                Matcher vectorMatcher = Pattern.compile("([A-Z]+)\\s*=\\s*([-+]?\\d*\\.?\\d+[eE][-+]?\\d+)")
                        .matcher(line);
                while (vectorMatcher.find()) {
                    String key = vectorMatcher.group(1);
                    BigDecimal value = new BigDecimal(vectorMatcher.group(2));
                    JSONObject currentVector = vectorData.optJSONObject(vectorData.keys().next());
                    if (currentVector != null) {
                        currentVector.put(key, value);
                    }
                }
            }
        }
    }

    if (!geophysicalProperties.isEmpty()) { 
      result.put("GEOPHYSICAL PROPERTIES", geophysicalProperties); 
    }
    else { result.put("PHYSICAL DATA", physicalData); }
    result.put("HELIOCENTRIC ORBIT CHARACTERISTICS", heliocentricOrbit);
    result.put("Ephemeris Information", ephemerisInfo);
    result.put("$$SOE", vectorData);

    return result;
  }

  public static void main(String[] args) {
      try {
        // Example query: Earth from geocentric position, current position only
        HorizonsAPIClient client = new HorizonsAPIClient();
        LocalDateTime now = java.time.LocalDateTime.now();
        String startDT = now.toString();
        String endDT = now.plusDays((long) 1).toString();
        JSONObject result = client.getEphemeris("399", "500@0", startDT, endDT, "1h");
        JSONObject parsedResult = parseData(result.get("result").toString());
          
        // Output the received data
        System.out.println("Ephemeris Data: " + parsedResult.toString(4)); // pretty print JSON
      } catch (Exception e) {
          e.printStackTrace();
      }
  }
}


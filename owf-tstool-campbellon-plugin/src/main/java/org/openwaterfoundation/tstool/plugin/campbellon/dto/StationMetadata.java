// StationMetadata - results from list-stations service, "metadata" object

/* NoticeStart

OWF TSTool CampbellON Plugin
Copyright (C) 2025-2027 Open Water Foundation

OWF TSTool CampbellON Plugin is free software:  you can redistribute it and/or modify
    it under the terms of the GNU General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    (at your option) any later version.

OWF TSTool CampbellON Plugin is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU General Public License for more details.

You should have received a copy of the GNU General Public License
    along with OWF TSTool CampbellON Plugin.  If not, see <https://www.gnu.org/licenses/>.

NoticeEnd */

package org.openwaterfoundation.tstool.plugin.campbellon.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import RTi.Util.Message.Message;

/**
 * CampbellON API "list-stations" "metadata" object.
 * <pre>

 B - values are in both Campbell Cloud and CampbellOn
 O - values are in CampbellOn only
 C - values are in Campbell Cloud only
 
 CampbellOn:
 
===="metadata": {
 B    "$profile": "station",
      "$relationships": {
        "assets": {
          "profile": "ASSET",
          "type": "CHILD_OF"
        }
      },
 B    "$version": 1,
 B    "assets": [
        "0427bc94-90b6-4848-9e97-c56d80e7cf80"
      ],
 B    "description": "RangeVUE station",
 B    "location": {
 B      "elevation": 1620,
 B      "latitude": 41.11295,
 B      "longitude": -76.6865
      },
 B    "name": "W Br Chillisquaque at PA-44"
====},
 
 Old Campbell Cloud:
 
  {
===="metadata": {
 B    "location": {
 B      "elevation": 121,
 B      "longitude": 2.159059712412,
 B      "latitude": 41.414280730711
      },
 B    "$profile": "station",
 B    "$version": 1,
 B    "name": "Barcelona",
 B    "assets": [
        "76437aaf-5eee-4be6-9de8-2b4a4868c634"
      ],
 B    "description": "Campbell Scientific Regional Office"
====},
    "created_by": "cfd003d2-8d2c-4bc6-9eff-0b2ea62b5550",
    "id": "0055a718-2116-48a6-aec2-4dc16a4199bd",
    "created_ts": 1715682647131
  },
 * </pre>
 */
@JsonIgnoreProperties(ignoreUnknown=true)
public class StationMetadata {
	/**
	 * Location.
	 */
	private Location location = null;

	/**
	 * "$profile"
	 */
	@JsonProperty("$profile")
	private String profile = "";

	/**
	 * "$version"
	 */
	@JsonProperty("$version")
	private Integer version = null;

	/**
	 * "$assets"
	 */
	@JsonProperty("assets")
	private List<String> assets = null;

	/**
	 * "name"
	 */
	@JsonProperty("name")
	private String name = "";

	/**
	 * "description"
	 */
	@JsonProperty("description")
	private String description = "";

	/**
	 * Default constructor used by Jackson.
	 */
	public StationMetadata () {
	}

	/**
	 * Clean the data.
	 * No cleanup is currently needed - this was used in troubleshooting.
	 */
	public void cleanData () {
	}

	/**
	 * Return the station metadata location.
	 * @return the station metadata location.
	 */
	public Location getLocation () {
		return this.location;
	}

	/**
	 * Return the station asset identifiers.
	 * @return the station asset identifiers.
	 */
	public List<String> getAssets () {
		return this.assets;
	}

	/**
	 * Return the station metadata description.
	 * @return the station metadata description.
	 */
	public String getDescription () {
		return this.description;
	}

	/**
	 * Return the station metadata name.
	 * @return the station metadata name.
	 */
	public String getName () {
		return this.name;
	}

	/**
	 * Return the station metadata profile.
	 * @return the station metadata profile.
	 */
	public String getProfile () {
		return this.profile;
	}

	/**
	 * Return the station metadata version.
	 * @return the station metadata version.
	 */
	public Integer getVersion () {
		return this.version;
	}
}

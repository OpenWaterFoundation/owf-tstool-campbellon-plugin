// Datastream - results from 'datastream' service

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

/**
 * CampbellON API "datastream" object, for example:
<pre>

 B - values are in both Campbell Cloud and CampbellOn
 b - values are in both Campbell Cloud and CampbellOn, but different design
 O - values are in CampbellOn only
 C - values are in Campbell Cloud only

CampbellOn:

[
  {
    "updated_by": "0fbc0696-df4a-4def-b656-07f266a0a6bc",
    "updated_ts": 1764706982944,
 B  "id": "019a4ab5-bba4-79d5-81cf-04eb7d52b9fd",
 B  "created_by": "00000000-0000-0000-0000-000000000002",
===="metadata": {
 B    "$profile": "datastream",
 O    "$relationships": {
        "asset_id": {
          "profile": "ASSET",
          "type": "PARENT_OF"
        },
        "station_id": {
          "profile": "STATION",
          "type": "PARENT_OF"
        }
      },
 B    "$version": 1,
 B    "alias": "recordrainvue10in",
 b    "asset_id": [                                          Now an array and previously not in metadata.
        "e284ba8f-02ce-438c-8d83-4170ef910cbb"
      ],
 B    "field": "record",
 b    "station_id": [                                        Now an array and previously not in metadata.
        "7130b1c3-8ed9-480c-9714-935ccfbe9ae1"
      ],
 b    "status": "active",
 b    "table": "RainVUE10in"
====},
 B  "created_ts": 1762190015396
  },


Older Campbell Cloud:

[
  {
 b  "station_id": "1bfdaf3d-f921-4fcd-88bf-33e8dabd5be2",
 B  "created_ts": 1695669740067,
 B  "created_by": "b7f5814f-df9d-43e2-b790-a6209cd84bb8",
===="metadata": {
 B    "status": "active",
      "aggregate_func": null,
 B    "table": "ClimaVUE50",
 B    "alias": "record@climavue50",
 B    "$version": 1,
 B    "$profile": "datastream",
 B    "field": "record"
====},
 b  "asset_id": "e4256734-c1a3-43b9-a7a1-62f040fd59d6",
    "organization_id": "867e3a14-7614-47a2-a5fa-73e831cfc170",
 B  "id": "018acdca-e223-7405-a060-b23851d878b3"
  },
</pre>
 */
@JsonIgnoreProperties(ignoreUnknown=true)
public class Datastream {
	// List in the order shown above.

	/**
	 * "created_ts"
	 */
	@JsonProperty("created_ts")
	private Long createdTimestamp = null;

	/**
	 * "created_by"
	 */
	@JsonProperty("created_by")
	private String createdBy = "";
	
	/**
	 * Datastream metadata.
	 */
	private DatastreamMetadata metadata = null;

	/**
	 * "organization_id"
	 */
	@JsonProperty("organization_id")
	private String organizationId = "";

	/**
	 * "id"
	 */
	@JsonProperty("id")
	private String id = "";
	
	/**
	 * Constructor needed by Jackson.
	 */
	public Datastream ( ) {
	}

	/**
	 * Find a datastream given the datastream ID.
	 * @param datastreams the list of datastream to search
	 * @param datastreamId datastream identifier to match.
	 * @return a datastream that matches the requested datastream ID, or null if not found
	 */
	public static Datastream findDatastreamForDatastreamId ( List<Datastream> datastreams, String datastreamId ) {
		Datastream foundDatastream = null;
		if ( datastreamId == null ) {
			return null;
		}
		if ( datastreams != null ) {
			for ( Datastream datastream : datastreams ) {
				if ( datastream.getId().equals(datastreamId) ) {
					foundDatastream = datastream;
					break;
				}
			}
		}
		return foundDatastream;
	}

	/**
	 * Return the asset ID, or null if no single ID is available.
	 * For CampbellOn, the asset ID is in the metadata.
	 * @return the asset ID
	 */
	public String getAssetId () {
		if ( this.metadata == null ) {
			return null;
		}
		else {
			return this.metadata.getAssetId();
		}
	}

	/**
	 * Return the created by ID.
	 * @return the created by ID
	 */
	public String getCreatedBy () {
		return this.createdBy;
	}

	/**
	 * Return the created timestamp.
	 * @return the created timestamp
	 */
	public Long getCreatedTimestamp () {
		return this.createdTimestamp;
	}

	/**
	 * Return the ID.
	 * @return the ID
	 */
	public String getId () {
		return this.id;
	}

	/**
	 * Return the metadata.
	 * @return the metadata
	 */
	public DatastreamMetadata getMetadata () {
		return this.metadata;
	}

	/**
	 * Return the organization ID.
	 * @return the organization ID
	 */
	public String getOrganizationId () {
		return this.organizationId;
	}

	/**
	 * Return the station ID, or null if no single station ID is available.
	 * For CampbellOn, the asset ID is in the metadata.
	 * @return the station ID
	 */
	public String getStationId () {
		if ( this.metadata == null ) {
			return null;
		}
		else {
			return this.metadata.getStationId();
		}
	}

}

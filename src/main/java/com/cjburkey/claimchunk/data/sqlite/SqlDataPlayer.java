package com.cjburkey.claimchunk.data.sqlite;


import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Table(name = "player_data")
public class SqlDataPlayer {

    @Id
    @Column(name = "player_uuid")
    public String uuid;

    @Column(name = "last_ign")
    public String lastIgn;

    @Column(name = "chunk_name")
    public String chunkName;

    @Column(name = "last_online_time")
    public long lastOnlineTime;

    @Column(name = "alerts_enabled")
    public boolean alert;

    @Column(name = "extra_max_claims")
    public int extraMaxClaims;
}

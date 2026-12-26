package edu.upc.dsa.domain.models;

public class Video {
    private String video;
    private String description;

    public Video() { }

    public Video(String video, String description) {
        this.video = video;
        this.description = description;
    }

    public String getVideo() { return video; }
    public void setVideo(String video) { this.video = video; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}

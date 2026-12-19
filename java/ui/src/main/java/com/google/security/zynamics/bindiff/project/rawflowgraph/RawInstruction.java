// Copyright 2011-2024 Google LLC
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//     https://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package com.google.security.zynamics.bindiff.project.rawflowgraph;

import static com.google.common.base.Preconditions.checkNotNull;

import com.google.security.zynamics.bindiff.enums.EInstructionHighlighting;
import com.google.security.zynamics.zylib.disassembly.IAddress;
import com.google.security.zynamics.zylib.gui.zygraph.realizers.ECommentPlacement;
import java.util.ArrayList;
import java.util.List;

public class RawInstruction {
  private final IAddress address;

  private final String mnemonic;
  private final int maxMnemonicLen;
  private final byte[] taggedOperandDisassembly;
  private final long[] callTargetAddresses;

  private List<RawInstructionComment> comments;

  RawInstruction(RawInstruction source) {
    this(
        source.address,
        source.mnemonic,
        source.maxMnemonicLen,
        source.taggedOperandDisassembly,
        source.callTargetAddresses,
        List.of());
    if (!source.comments.isEmpty()) {
      comments = new ArrayList<>(source.comments.size());
      for (var comment : source.comments) {
        comments.add(new RawInstructionComment(comment));
      }
    }
  }

  public RawInstruction(
      final IAddress address,
      final String mnemonic,
      final int maxMnemonicLen,
      final byte[] taggedOperandDisassembly,
      final long[] callTargetAddr,
      final List<RawInstructionComment> comments) {
    this.address = checkNotNull(address);
    this.mnemonic = checkNotNull(mnemonic);
    this.maxMnemonicLen = maxMnemonicLen;
    this.taggedOperandDisassembly = checkNotNull(taggedOperandDisassembly);
    this.callTargetAddresses = checkNotNull(callTargetAddr);
    // A reader can supply the same imported comment to multiple independently edited rows.
    if (checkNotNull(comments).isEmpty()) {
      this.comments = List.of();
    } else {
      this.comments = new ArrayList<>(comments.size());
      for (var comment : comments) {
        this.comments.add(new RawInstructionComment(comment.getText(), comment.getPlacement()));
      }
    }
  }

  public IAddress getAddress() {
    return address;
  }

  public long[] getCallTargetAddresses() {
    return callTargetAddresses;
  }

  public List<RawInstructionComment> getComments() {
    return comments;
  }

  public String getMnemonic() {
    return mnemonic;
  }

  public int getMaxMnemonicLen() {
    return maxMnemonicLen;
  }

  public int getOperandLength() {
    int counter = 0;
    for (final byte b : taggedOperandDisassembly) {
      if (!EInstructionHighlighting.validOrdinal(b)) {
        ++counter;
      }
    }
    return counter;
  }

  public byte[] getOperands() {
    return taggedOperandDisassembly;
  }

  public boolean hasComments() {
    for (var comment : comments) {
      if (!comment.getText().isEmpty()) {
        return true;
      }
    }
    return false;
  }

  public boolean isCall() {
    return callTargetAddresses.length > 0;
  }

  public String getComment(ECommentPlacement placement) {
    for (var comment : comments) {
      if (comment.getPlacement() == placement) {
        return comment.getText();
      }
    }
    return "";
  }

  public void setComment(final String text, final ECommentPlacement commentPlacement) {
    checkNotNull(text);
    checkNotNull(commentPlacement);
    for (var comment : comments) {
      if (comment.getPlacement() == commentPlacement) {
        // Retain a cleared comment until its database deletion has been committed.
        comment.setText(text);
        return;
      }
    }
    if (!text.isEmpty()) {
      var comment = new RawInstructionComment("", commentPlacement);
      comment.setText(text);
      if (comments.isEmpty()) {
        comments = new ArrayList<>(2);
      }
      comments.add(comment);
    }
  }
}
